package com.example.retrophone.client;

import com.example.retrophone.RetroPhone;
import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.data.PhotoStore;
import com.example.retrophone.client.notification.NotificationManager;
import com.example.retrophone.client.notification.NotificationRenderer;
import com.example.retrophone.client.ui.PhoneRenderer;
import com.example.retrophone.client.video.Video;
import com.example.retrophone.client.net.RelayService;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class RetroPhoneClient implements ClientModInitializer {
    public static KeyBinding toggleKey;
    public static KeyBinding modeKey;

    @Override
    public void onInitializeClient() {
        PhoneData.load();

        KeyBinding.Category category = KeyBinding.Category.create(RetroPhone.id("main"));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.retrophone.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, category));
        modeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.retrophone.mode", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, category));

        HudElementRegistry.addLast(RetroPhone.id("phone"), (context, tickCounter) -> {
            PhoneRenderer.render(context);
            NotificationRenderer.render(context);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            RelayService.tick(client); // also in menus, so the connection can time out
            if (client.player == null) return;
            PhoneController.get().tick(client);
            NotificationManager.get().tick();
            CallClient.get().tick();
            PhotoStore.tick(client);
            Video.tick(client);
        });

        // Only the phone overlay closes on leaving a server; calls continue while you switch.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> PhoneController.get().reset()));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> RelayService.disconnect());
    }
}
