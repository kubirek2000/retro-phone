package com.example.retrophone.client.notification;

import com.example.retrophone.client.data.PhoneData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** All phone sounds, scaled by the phone volume setting. */
public final class NotificationSounds {
    public static void play(NotificationType type) {
        switch (type) {
            case INCOMING_CALL -> play(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.2f);
            case NEW_MESSAGE -> play(SoundEvents.UI_BUTTON_CLICK.value(), 1.5f);
            case MISSED_CALL -> play(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.8f);
            default -> play(SoundEvents.UI_TOAST_IN, 1.0f);
        }
    }

    public static void click() {
        play(SoundEvents.UI_BUTTON_CLICK.value(), 1.8f);
    }

    public static void beep(float pitch) {
        play(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), pitch);
    }

    private static void play(SoundEvent sound, float pitch) {
        MinecraftClient client = MinecraftClient.getInstance();
        float volume = PhoneData.get().volume;
        if (client.player != null && volume > 0) client.player.playSound(sound, volume, pitch);
    }

    private NotificationSounds() {}
}
