import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/**
 * Retro Phone relay: a small WebSocket server without dependencies.
 * Run with JDK 21:  java Relay.java [--port 8080] [--password secret] [--offline]
 * The environment variables PORT and RELAY_PASSWORD work too (used by cloud hosts).
 * --offline trusts any player name (no account check). Use it only for testing or among friends.
 * Wire format must match client/net/Protocol.java.
 */
public class Relay {
    static final int VERSION = 3, MAX_CLIENT_FRAME = 16384, MAX_USERS = 100, MAX_CONNECTIONS = 150;
    static final int CHALLENGE = 1, WELCOME = 2, DENIED = 3, PRESENCE = 4, CALL_STATE = 5, NOTICE = 6,
            FRIEND_REQUEST = 7, FRIEND_ADDED = 8;
    static final int HELLO = 10, CALL = 11, ANSWER = 12, HANGUP = 13, FRIENDS = 14, INVITE = 15, INVITE_ANSWER = 16, MESSAGE = 20, VOICE = 21, PING = 22, VIDEO = 23;
    static final int RINGING = 0, ACCEPTED = 1, REJECTED = 2, ENDED = 3, BUSY = 4;

    static String password = "";
    static boolean offline;

    /** All shared state below is guarded by this lock. Nothing blocking happens while it is held. */
    static final Object LOCK = new Object();
    static final Map<UUID, Client> CLIENTS = new LinkedHashMap<>();
    static final Semaphore CONNECTIONS = new Semaphore(MAX_CONNECTIONS);
    static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor();
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    static final class Call {
        final Client caller, callee;
        boolean accepted;
        Call(Client caller, Client callee) { this.caller = caller; this.callee = callee; }
        Client other(Client one) { return one == caller ? callee : caller; }
    }

    static final class Client {
        final Socket socket;
        final LinkedBlockingQueue<byte[]> outgoing = new LinkedBlockingQueue<>(200);
        UUID id;
        String name;
        Call call;
        Set<UUID> friends = Set.of();
        /** Accounts that invited this client and wait for an answer. */
        final Set<UUID> invites = new HashSet<>();
        long lastInvite;
        long lastMessage, lastCall, voiceWindow;
        int voiceCount, videoCount;
        long videoWindow;

        Client(Socket socket) { this.socket = socket; }

        void send(byte[] frame) {
            if (!outgoing.offer(frame)) close(); // a client that stopped reading
        }

        void close() {
            try { socket.close(); } catch (IOException ignored) { }
        }
    }

    interface Body { void write(DataOutputStream out) throws IOException; }

    static byte[] frame(int type, Body body) {
        try {
            var bytes = new ByteArrayOutputStream();
            var out = new DataOutputStream(bytes);
            out.writeByte(type);
            body.write(out);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Sends one unmasked binary WebSocket frame. */
    static void write(OutputStream out, int opcode, byte[] data) throws IOException {
        synchronized (out) {
            out.write(0x80 | opcode);
            if (data.length < 126) {
                out.write(data.length);
            } else {
                out.write(126);
                out.write(data.length >> 8);
                out.write(data.length);
            }
            out.write(data);
            out.flush();
        }
    }

    /** Reads the next binary message, answering WebSocket pings on the way. */
    static DataInputStream read(DataInputStream in, OutputStream out) throws IOException {
        var message = new ByteArrayOutputStream();
        while (true) {
            int first = in.readUnsignedByte(), second = in.readUnsignedByte();
            int opcode = first & 0x0F;
            long length = second & 0x7F;
            if (length == 126) length = in.readUnsignedShort();
            else if (length == 127) length = in.readLong();
            // Browsers and clients must mask; anything large is an attack or a mistake.
            if ((second & 0x80) == 0 || length < 0 || length + message.size() > MAX_CLIENT_FRAME) {
                throw new IOException("bad frame");
            }
            byte[] mask = new byte[4], data = new byte[(int) length];
            in.readFully(mask);
            in.readFully(data);
            for (int i = 0; i < data.length; i++) data[i] ^= mask[i % 4];
            if (opcode == 8) throw new EOFException("closed");
            if (opcode == 9) {
                write(out, 10, data);
                continue;
            }
            if (opcode == 10) continue;
            message.write(data);
            if ((first & 0x80) != 0) {
                if (message.size() == 0) throw new IOException("empty message");
                return new DataInputStream(new ByteArrayInputStream(message.toByteArray()));
            }
        }
    }

    /** Reads the HTTP request; upgrades to WebSocket, or answers 200 for the host's health checks. */
    static boolean upgrade(DataInputStream in, OutputStream out) throws IOException {
        var head = new StringBuilder();
        while (!head.toString().endsWith("\r\n\r\n")) {
            head.append((char) in.readUnsignedByte());
            if (head.length() > 8192) throw new IOException("headers too long");
        }
        Matcher key = Pattern.compile("(?im)^Sec-WebSocket-Key:\\s*(\\S+)").matcher(head);
        if (!key.find()) {
            out.write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                    .getBytes(StandardCharsets.US_ASCII));
            out.flush();
            return false;
        }
        String accept;
        try {
            accept = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1").digest(
                    (key.group(1) + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        out.write(("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + accept + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.flush();
        return true;
    }

    static UUID readUuid(DataInputStream in) throws IOException { return new UUID(in.readLong(), in.readLong()); }

    static void writeUuid(DataOutputStream out, UUID id) throws IOException {
        out.writeLong(id.getMostSignificantBits());
        out.writeLong(id.getLeastSignificantBits());
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        password = System.getenv().getOrDefault("RELAY_PASSWORD", "");
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--port" -> port = Integer.parseInt(args[++i]);
                case "--password" -> password = args[++i];
                case "--offline" -> offline = true;
                default -> throw new IllegalArgumentException("Unknown option " + args[i]);
            }
        }
        try (var server = new ServerSocket(port)) {
            System.out.println("Retro Phone relay on port " + server.getLocalPort()
                    + (offline ? " (OFFLINE: names are not verified)" : ""));
            while (true) {
                Socket socket = server.accept();
                if (!CONNECTIONS.tryAcquire()) {
                    socket.close();
                    continue;
                }
                Thread.ofVirtual().start(() -> {
                    try { serve(socket); } finally { CONNECTIONS.release(); }
                });
            }
        }
    }

    static void serve(Socket socket) {
        var client = new Client(socket);
        Thread writer = null;
        // A deadline for the whole handshake, so slow senders cannot hold a slot.
        var deadline = TIMER.schedule(client::close, 20, TimeUnit.SECONDS);
        try (socket) {
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(15_000);
            var in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            var out = new BufferedOutputStream(socket.getOutputStream());
            if (!upgrade(in, out)) return;
            String denied = login(client, in, out);
            if (denied != null) {
                write(out, 2, frame(DENIED, b -> b.writeUTF(denied)));
                return;
            }
            deadline.cancel(false);
            socket.setSoTimeout(45_000);
            client.send(frame(WELCOME, b -> { }));
            writer = Thread.ofVirtual().start(() -> {
                try {
                    while (true) write(out, 2, client.outgoing.take());
                } catch (InterruptedException ignored) {
                } catch (IOException e) {
                    client.close();
                }
            });
            join(client);
            while (true) handle(client, read(in, out));
        } catch (IOException | RuntimeException e) {
            // disconnected or misbehaving client
        } finally {
            deadline.cancel(false);
            leave(client);
            if (writer != null) writer.interrupt();
        }
    }

    static String login(Client client, DataInputStream in, OutputStream out) throws IOException {
        byte[] random = new byte[16];
        new SecureRandom().nextBytes(random);
        String nonce = HexFormat.of().formatHex(random);
        write(out, 2, frame(CHALLENGE, b -> {
            b.writeInt(VERSION);
            b.writeUTF(nonce);
            b.writeBoolean(!offline);
        }));
        DataInputStream hello = read(in, out);
        if (hello.readByte() != HELLO) return "Bad login";
        String name = hello.readUTF(), clientNonce = hello.readUTF(), given = hello.readUTF();
        if (!MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8),
                password.getBytes(StandardCharsets.UTF_8))) return "Wrong relay password";
        if (!name.matches("[A-Za-z0-9_]{1,16}")) return "Invalid player name";
        if (offline) {
            client.id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
            client.name = name;
            return null;
        }
        return verify(client, name, nonce, clientNonce) ? null : "Account not verified";
    }

    /** Asks Mojang whether this player really performed the "join" for our hash. */
    static boolean verify(Client client, String name, String nonce, String clientNonce) {
        try {
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1")
                    .digest(("retrophone:" + nonce + ":" + clientNonce).getBytes(StandardCharsets.UTF_8)));
            var request = HttpRequest.newBuilder(URI.create(
                            "https://sessionserver.mojang.com/session/minecraft/hasJoined?username="
                                    + name + "&serverId=" + hash))
                    .timeout(Duration.ofSeconds(8)).build();
            var response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            Matcher id = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-f]{32})\"").matcher(response.body());
            if (response.statusCode() != 200 || !id.find()) return false;
            client.id = UUID.fromString(id.group(1).replaceFirst(
                    "(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
            client.name = name;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static void join(Client client) {
        synchronized (LOCK) {
            Client old = CLIENTS.get(client.id);
            if (old == null && CLIENTS.size() >= MAX_USERS) {
                client.close();
                return;
            }
            if (old != null) { // the same account connected again
                drop(old);
                old.close();
            }
            CLIENTS.put(client.id, client);
            presence();
        }
        System.out.println(client.name + " connected");
    }

    static void leave(Client client) {
        synchronized (LOCK) {
            if (client.id == null || CLIENTS.get(client.id) != client) return;
            drop(client);
            presence();
        }
        System.out.println(client.name + " disconnected");
    }

    private static void drop(Client client) {
        if (client.call != null) end(client.call, null); // a lost connection is not a rejection
        CLIENTS.remove(client.id);
    }

    private static boolean friends(Client a, Client b) {
        return a != b && a.friends.contains(b.id) && b.friends.contains(a.id);
    }

    /** Everyone sees only their online friends, and only if the friendship is mutual. */
    private static void presence() {
        for (Client to : CLIENTS.values()) {
            List<Client> visible = CLIENTS.values().stream().filter(other -> friends(to, other)).toList();
            to.send(frame(PRESENCE, b -> {
                b.writeInt(visible.size());
                for (Client other : visible) {
                    writeUuid(b, other.id);
                    b.writeUTF(other.name);
                }
            }));
        }
    }

    static void handle(Client client, DataInputStream in) throws IOException {
        int type = in.readByte();
        long now = System.currentTimeMillis();
        synchronized (LOCK) {
            if (CLIENTS.get(client.id) != client) return;
            switch (type) {
                case MESSAGE -> {
                    Client to = CLIENTS.get(readUuid(in));
                    String text = in.readUTF().replaceAll("[\\p{Cntrl}\u00a7]", "").trim();
                    if (text.isEmpty() || text.length() > 160) return;
                    if (to == null || !friends(client, to)) {
                        notice(client, "Not delivered: player offline");
                    } else if (now - client.lastMessage < 500) {
                        notice(client, "Not delivered: too fast");
                    } else {
                        client.lastMessage = now;
                        to.send(frame(MESSAGE, b -> {
                            writeUuid(b, client.id);
                            b.writeUTF(client.name);
                            b.writeUTF(text);
                        }));
                    }
                }
                case CALL -> call(client, readUuid(in), now);
                case ANSWER -> {
                    boolean accept = in.readBoolean();
                    Call call = client.call;
                    if (call == null || call.accepted || call.callee != client) return;
                    if (!accept) {
                        end(call, client);
                        return;
                    }
                    call.accepted = true;
                    state(call.caller, ACCEPTED, call.callee.id, call.callee.name, false);
                    state(call.callee, ACCEPTED, call.caller.id, call.caller.name, false);
                }
                case HANGUP -> {
                    UUID peer = readUuid(in);
                    if (client.call != null && client.call.other(client).id.equals(peer)) end(client.call, client);
                }
                case VOICE -> {
                    byte[] audio = in.readAllBytes();
                    if (client.call == null || !client.call.accepted || audio.length > 200) return;
                    if (now - client.voiceWindow >= 1000) {
                        client.voiceWindow = now;
                        client.voiceCount = 0;
                    }
                    if (++client.voiceCount > 60) return; // 50 frames per second is normal
                    Client to = client.call.other(client);
                    if (to.outgoing.size() < 50) to.send(frame(VOICE, b -> b.write(audio)));
                }
                case FRIENDS -> {
                    int count = in.readInt();
                    if (count < 0 || count > 50) return;
                    Set<UUID> ids = new HashSet<>();
                    for (int i = 0; i < count; i++) ids.add(readUuid(in));
                    client.friends = ids;
                    if (client.call != null && !friends(client, client.call.other(client))) end(client.call, null);
                    presence();
                }
                case INVITE -> {
                    String name = in.readUTF();
                    if (now - client.lastInvite < 3000) {
                        notice(client, "Wait a moment before the next invite");
                        return;
                    }
                    client.lastInvite = now;
                    Client to = CLIENTS.values().stream()
                            .filter(c -> c != client && c.name.equalsIgnoreCase(name)).findFirst().orElse(null);
                    if (to == null) {
                        notice(client, "Player is not online on the phone");
                    } else if (to.invites.size() < 20) {
                        to.invites.add(client.id);
                        to.send(frame(FRIEND_REQUEST, b -> {
                            writeUuid(b, client.id);
                            b.writeUTF(client.name);
                        }));
                        notice(client, "Invite sent to " + to.name);
                    }
                }
                case INVITE_ANSWER -> {
                    UUID from = readUuid(in);
                    boolean accept = in.readBoolean();
                    // Only a real, pending invite can be answered.
                    if (!client.invites.remove(from) || !accept) return;
                    Client inviter = CLIENTS.get(from);
                    if (inviter == null) {
                        notice(client, "They went offline, invite again later");
                        return;
                    }
                    added(inviter, client);
                    added(client, inviter);
                }
                case VIDEO -> {
                    byte[] picture = in.readAllBytes();
                    if (client.call == null || !client.call.accepted || picture.length > 14000) return;
                    if (now - client.videoWindow >= 1000) {
                        client.videoWindow = now;
                        client.videoCount = 0;
                    }
                    if (++client.videoCount > 10) return;
                    Client to = client.call.other(client);
                    if (to.outgoing.size() < 5) to.send(frame(VIDEO, b -> b.write(picture)));
                }
                case PING -> client.send(frame(PING, b -> { }));
                default -> { }
            }
        }
    }

    private static void call(Client caller, UUID target, long now) {
        if (caller.call != null) return;
        Client callee = CLIENTS.get(target);
        if (callee == null || !friends(caller, callee)) {
            state(caller, REJECTED, target, "Unavailable", false);
            return;
        }
        if (callee.call != null || now - caller.lastCall < 2000) {
            state(caller, BUSY, target, callee.name, false);
            return;
        }
        caller.lastCall = now;
        Call call = new Call(caller, callee);
        caller.call = call;
        callee.call = call;
        state(caller, RINGING, callee.id, callee.name, false);
        state(callee, RINGING, caller.id, caller.name, true);
        TIMER.schedule(() -> {
            synchronized (LOCK) {
                if (caller.call == call && !call.accepted) end(call, null);
            }
        }, 30, TimeUnit.SECONDS);
    }

    /** @param by who hung up, or null for a ring timeout. */
    private static void end(Call call, Client by) {
        call.caller.call = null;
        call.callee.call = null;
        boolean rejected = !call.accepted && by == call.callee;
        state(call.caller, rejected ? REJECTED : ENDED, call.callee.id, "", false);
        state(call.callee, ENDED, call.caller.id, "", false);
    }

    private static void state(Client to, int state, UUID peer, String name, boolean incoming) {
        to.send(frame(CALL_STATE, b -> {
            b.writeByte(state);
            writeUuid(b, peer);
            b.writeUTF(name);
            b.writeBoolean(incoming);
        }));
    }

    private static void added(Client to, Client friend) {
        to.send(frame(FRIEND_ADDED, b -> {
            writeUuid(b, friend.id);
            b.writeUTF(friend.name);
        }));
    }

    private static void notice(Client to, String text) {
        to.send(frame(NOTICE, b -> b.writeUTF(text)));
    }
}
