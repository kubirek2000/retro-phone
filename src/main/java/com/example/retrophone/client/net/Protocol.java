package com.example.retrophone.client.net;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Wire format shared with relay/Relay.java: one binary WebSocket message = one type byte and the fields.
 * If you change anything here, change the relay too.
 */
public final class Protocol {
    public static final int VERSION = 3;
    public static final int MAX_FRAME = 65536;
    public static final int MAX_MESSAGE = 160;

    // relay -> client
    public static final int CHALLENGE = 1, WELCOME = 2, DENIED = 3, PRESENCE = 4, CALL_STATE = 5, NOTICE = 6,
            FRIEND_REQUEST = 7, FRIEND_ADDED = 8;
    // client -> relay
    public static final int HELLO = 10, CALL = 11, ANSWER = 12, HANGUP = 13,
            FRIENDS = 14, INVITE = 15, INVITE_ANSWER = 16;
    // both directions
    public static final int MESSAGE = 20, VOICE = 21, PING = 22, VIDEO = 23;

    public static final int MAX_FRIENDS = 50;
    public static final int RINGING = 0, ACCEPTED = 1, REJECTED = 2, ENDED = 3, BUSY = 4;

    public interface Body {
        void write(DataOutputStream out) throws IOException;
    }

    public static byte[] frame(int type, Body body) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(type);
            body.write(out);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e); // writing to memory cannot fail
        }
    }

    public static void writeUuid(DataOutputStream out, UUID id) throws IOException {
        out.writeLong(id.getMostSignificantBits());
        out.writeLong(id.getLeastSignificantBits());
    }

    public static UUID readUuid(DataInputStream in) throws IOException {
        return new UUID(in.readLong(), in.readLong());
    }

    /**
     * The value proven to Mojang. The "retrophone:" prefix and the client's own nonce mean a
     * malicious relay cannot choose it, so it cannot reuse the proof to log in elsewhere.
     */
    public static String serverHash(String relayNonce, String clientNonce) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1")
                    .digest(("retrophone:" + relayNonce + ":" + clientNonce).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Protocol() {}
}
