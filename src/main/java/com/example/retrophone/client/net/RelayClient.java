package com.example.retrophone.client.net;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.LinkedBlockingQueue;

/** Connection to the relay with automatic reconnect. No Minecraft classes, so it can be tested alone. */
public final class RelayClient {
    public record Peer(UUID id, String name) {}

    public record Config(String url, String password, String username) {}

    /** Proves ownership of the Minecraft account (only called if the relay asks for it). */
    public interface Authenticator {
        void join(String serverHash) throws Exception;
    }

    /** Callbacks arrive on the network thread. */
    public interface Listener {
        void status(String status);
        void presence(List<Peer> peers);
        void message(UUID sender, String name, String text);
        void call(int state, UUID peer, String name, boolean incoming);
        void voice(byte[] audio);
        void video(byte[] jpeg);
        void notice(String text);
        void friendRequest(UUID from, String name);
        void friendAdded(UUID id, String name);
        /** Logged in: time to send the friend list. */
        void online();
        void disconnected();
    }

    private static final int RETRY_MS = 5000;
    private static final int MAX_BACKLOG = 25;

    private final Config config;
    private final Authenticator authenticator;
    private final Listener listener;
    private final LinkedBlockingQueue<byte[]> outgoing = new LinkedBlockingQueue<>();
    private volatile boolean running = true;
    private volatile boolean ready;
    private volatile WebSocket socket;
    private Thread thread;

    public RelayClient(Config config, Authenticator authenticator, Listener listener) {
        this.config = config;
        this.authenticator = authenticator;
        this.listener = listener;
    }

    public void start() {
        thread = new Thread(this::run, "retrophone-relay");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        ready = false;
        closeSocket();
        if (thread != null) thread.interrupt();
    }

    public boolean isReady() { return ready; }

    public void sendMessage(UUID to, String text) {
        queue(Protocol.frame(Protocol.MESSAGE, out -> {
            Protocol.writeUuid(out, to);
            out.writeUTF(text);
        }));
    }

    public void call(UUID to) {
        queue(Protocol.frame(Protocol.CALL, out -> Protocol.writeUuid(out, to)));
    }

    public void answer(boolean accept) {
        queue(Protocol.frame(Protocol.ANSWER, out -> out.writeBoolean(accept)));
    }

    public void hangUp(UUID peer) {
        queue(Protocol.frame(Protocol.HANGUP, out -> Protocol.writeUuid(out, peer)));
    }

    public void friends(List<UUID> ids) {
        queue(Protocol.frame(Protocol.FRIENDS, out -> {
            out.writeInt(Math.min(ids.size(), Protocol.MAX_FRIENDS));
            for (int i = 0; i < Math.min(ids.size(), Protocol.MAX_FRIENDS); i++) Protocol.writeUuid(out, ids.get(i));
        }));
    }

    public void invite(String name) {
        queue(Protocol.frame(Protocol.INVITE, out -> out.writeUTF(name)));
    }

    public void answerInvite(UUID from, boolean accept) {
        queue(Protocol.frame(Protocol.INVITE_ANSWER, out -> {
            Protocol.writeUuid(out, from);
            out.writeBoolean(accept);
        }));
    }

    /** Voice is dropped instead of queued up when the connection cannot keep pace. */
    public void voice(byte[] audio) {
        if (outgoing.size() < MAX_BACKLOG) queue(Protocol.frame(Protocol.VOICE, out -> out.write(audio)));
    }

    /** Video gives way to voice and messages: a frame is only sent when the line is nearly idle. */
    public void video(byte[] jpeg) {
        if (outgoing.size() < 3) queue(Protocol.frame(Protocol.VIDEO, out -> out.write(jpeg)));
    }

    private void queue(byte[] frame) {
        if (ready) outgoing.add(frame);
    }

    /** "name.onrender.com" means wss://; write ws:// explicitly for an unencrypted local relay. */
    static URI address(String url) {
        String value = url.trim();
        if (value.startsWith("https://")) value = "wss://" + value.substring(8);
        else if (value.startsWith("http://")) value = "ws://" + value.substring(7);
        else if (!value.startsWith("ws://") && !value.startsWith("wss://")) value = "wss://" + value;
        return URI.create(value);
    }

    private void closeSocket() {
        WebSocket current = socket;
        if (current != null) current.abort();
    }

    /** Collects incoming messages; an empty array marks the end of the connection. */
    private static final class Inbox implements WebSocket.Listener {
        private static final byte[] CLOSED = new byte[0];
        final LinkedBlockingQueue<byte[]> frames = new LinkedBlockingQueue<>();
        private final ByteArrayOutputStream partial = new ByteArrayOutputStream();

        @Override
        public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
            byte[] bytes = new byte[data.remaining()];
            data.get(bytes);
            partial.writeBytes(bytes);
            if (partial.size() > Protocol.MAX_FRAME) {
                webSocket.abort();
                frames.add(CLOSED);
                return null;
            }
            if (last) {
                frames.add(partial.toByteArray());
                partial.reset();
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int status, String reason) {
            frames.add(CLOSED);
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            frames.add(CLOSED);
        }

        byte[] next(int seconds) throws IOException, InterruptedException {
            byte[] frame = frames.poll(seconds, TimeUnit.SECONDS);
            if (frame == null || frame.length == 0) throw new IOException("Connection closed");
            return frame;
        }
    }

    private void run() {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(90)).build();
        while (running) {
            String problem = "Relay unreachable";
            Thread writer = null;
            try {
                // A sleeping free host can take a minute to wake up.
                listener.status("Connecting (may take 1 min)");
                Inbox inbox = new Inbox();
                socket = http.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(90))
                        .buildAsync(address(config.url()), inbox).get(100, TimeUnit.SECONDS);
                if (!running) break;
                handshake(inbox);
                outgoing.clear();
                ready = true;
                listener.status("Online");
                listener.online();
                WebSocket current = socket;
                writer = new Thread(() -> write(current), "retrophone-relay-send");
                writer.setDaemon(true);
                writer.start();
                while (running) dispatch(inbox.next(45));
            } catch (Denied e) {
                problem = e.getMessage();
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                if (ready) problem = "Connection lost";
            } finally {
                ready = false;
                if (writer != null) writer.interrupt();
                closeSocket();
            }
            if (!running) break;
            listener.disconnected();
            listener.status(problem);
            try {
                Thread.sleep(RETRY_MS);
            } catch (InterruptedException e) {
                break;
            }
        }
        closeSocket();
    }

    private static final class Denied extends IOException {
        Denied(String reason) { super(reason); }
    }

    private void send(byte[] frame) throws Exception {
        socket.sendBinary(ByteBuffer.wrap(frame), true).get(20, TimeUnit.SECONDS);
    }

    private void handshake(Inbox inbox) throws Exception {
        DataInputStream challenge = read(inbox.next(20), Protocol.CHALLENGE);
        if (challenge.readInt() != Protocol.VERSION) throw new Denied("Relay version mismatch");
        String relayNonce = challenge.readUTF();
        boolean verify = challenge.readBoolean();

        byte[] random = new byte[16];
        new SecureRandom().nextBytes(random);
        String clientNonce = HexFormat.of().formatHex(random);
        if (verify) {
            try {
                authenticator.join(Protocol.serverHash(relayNonce, clientNonce));
            } catch (Exception e) {
                throw new Denied("Account check failed");
            }
        }
        send(Protocol.frame(Protocol.HELLO, body -> {
            body.writeUTF(config.username());
            body.writeUTF(clientNonce);
            body.writeUTF(config.password());
        }));

        byte[] reply = inbox.next(20);
        if (reply[0] == Protocol.DENIED) throw new Denied(read(reply, Protocol.DENIED).readUTF());
        read(reply, Protocol.WELCOME);
    }

    private static DataInputStream read(byte[] frame, int expected) throws IOException {
        if (frame[0] != expected) throw new IOException("Unexpected frame " + frame[0]);
        return new DataInputStream(new ByteArrayInputStream(frame, 1, frame.length - 1));
    }

    private void write(WebSocket target) {
        try {
            while (running && !Thread.currentThread().isInterrupted()) {
                // The regular ping is inbound traffic for the host, which keeps it awake.
                byte[] frame = outgoing.poll(15, TimeUnit.SECONDS);
                if (frame == null) frame = Protocol.frame(Protocol.PING, body -> { });
                target.sendBinary(ByteBuffer.wrap(frame), true).get(20, TimeUnit.SECONDS);
            }
        } catch (InterruptedException ignored) {
        } catch (Exception e) {
            target.abort();
        }
    }

    private void dispatch(byte[] frame) throws IOException {
        int type = frame[0];
        DataInputStream in = read(frame, type);
        switch (type) {
            case Protocol.PRESENCE -> {
                int count = in.readInt();
                List<Peer> peers = new ArrayList<>();
                for (int i = 0; i < count; i++) peers.add(new Peer(Protocol.readUuid(in), in.readUTF()));
                listener.presence(peers);
            }
            case Protocol.MESSAGE -> listener.message(Protocol.readUuid(in), in.readUTF(), in.readUTF());
            case Protocol.CALL_STATE -> listener.call(in.readByte(), Protocol.readUuid(in), in.readUTF(),
                    in.readBoolean());
            case Protocol.VOICE -> listener.voice(in.readAllBytes());
            case Protocol.VIDEO -> listener.video(in.readAllBytes());
            case Protocol.NOTICE -> listener.notice(in.readUTF());
            case Protocol.FRIEND_REQUEST -> listener.friendRequest(Protocol.readUuid(in), in.readUTF());
            case Protocol.FRIEND_ADDED -> listener.friendAdded(Protocol.readUuid(in), in.readUTF());
            default -> { } // PING and unknown types
        }
    }
}
