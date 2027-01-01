package com.example.retrophone;

import net.minecraft.util.Identifier;

/** Mod-wide constants. The mod is client only, so there is no common entrypoint. */
public final class RetroPhone {
    public static final String MOD_ID = "retrophone";

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    private RetroPhone() {}
}
