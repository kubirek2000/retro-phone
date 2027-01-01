package com.example.retrophone.voice;

import java.util.UUID;

/**
 * The only voice class the rest of the mod touches. It imports nothing from Simple Voice Chat,
 * so the mod still loads when SVC is not installed.
 */
public final class VoiceBridge {
    public interface Backend {
        boolean join(UUID a, UUID b);
        void leave(UUID a, UUID b);
    }

    private static volatile Backend backend;

    static void setBackend(Backend value) { backend = value; }

    /** @return true if both players were placed in a private voice group. */
    public static boolean join(UUID a, UUID b) {
        Backend current = backend;
        return current != null && current.join(a, b);
    }

    public static void leave(UUID a, UUID b) {
        Backend current = backend;
        if (current != null) current.leave(a, b);
    }

    private VoiceBridge() {}
}
