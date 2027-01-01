package com.example.retrophone.voice;

import com.example.retrophone.RetroPhone;
import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;

import java.util.UUID;

/** Loaded by Simple Voice Chat through the "voicechat" entrypoint, and by nothing else. */
public class PhoneVoicechatPlugin implements VoicechatPlugin, VoiceBridge.Backend {
    private VoicechatServerApi api;

    @Override
    public String getPluginId() {
        return RetroPhone.MOD_ID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, event -> {
            api = event.getVoicechat();
            VoiceBridge.setBackend(this);
        });
        registration.registerEvent(VoicechatServerStoppedEvent.class, event -> {
            VoiceBridge.setBackend(null);
            api = null;
        });
    }

    @Override
    public boolean join(UUID a, UUID b) {
        VoicechatConnection first = api.getConnectionOf(a);
        VoicechatConnection second = api.getConnectionOf(b);
        // A player without the SVC client mod has no usable connection.
        if (first == null || second == null || !first.isInstalled() || !second.isInstalled()) return false;

        // Temporary (non persistent) groups disappear once the last member leaves.
        Group group = api.groupBuilder()
                .setName("Call " + UUID.randomUUID().toString().substring(0, 8))
                .setPassword(UUID.randomUUID().toString())
                .setType(Group.Type.ISOLATED)
                .setHidden(true)
                .setPersistent(false)
                .build();
        first.setGroup(group);
        second.setGroup(group);
        return true;
    }

    @Override
    public void leave(UUID a, UUID b) {
        for (UUID id : new UUID[]{a, b}) {
            VoicechatConnection connection = api.getConnectionOf(id);
            if (connection != null) connection.setGroup(null);
        }
    }
}
