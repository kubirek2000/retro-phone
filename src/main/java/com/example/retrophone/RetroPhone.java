package com.example.retrophone;

import com.example.retrophone.net.Payloads;
import com.example.retrophone.server.PhoneServer;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

/** Common entrypoint: runs on both the client and a dedicated server. */
public class RetroPhone implements ModInitializer {
    public static final String MOD_ID = "retrophone";

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Payloads.register();
        PhoneServer.register();
    }
}
