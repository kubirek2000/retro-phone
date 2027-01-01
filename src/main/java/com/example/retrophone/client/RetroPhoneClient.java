package com.example.retrophone.client;

import com.example.retrophone.RetroPhone;
import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.data.PhotoStore;
import com.example.retrophone.client.notification.NotificationManager;
import com.example.retrophone.client.notification.NotificationRenderer;
import com.example.retrophone.client.ui.PhoneRenderer;
import com.example.retrophone.net.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
            if (client.player == null) return;
            PhoneController.get().tick(client);
            NotificationManager.get().tick();
            CallClient.get().tick();
            PhotoStore.tick(client);
        });

        // Play payload handlers already run on the client thread.
        ClientPlayNetworking.registerGlobalReceiver(Payloads.ReceiveMessageS2CPayload.ID, (payload, context) ->
                CallClient.get().receiveMessage(payload.sender(), payload.senderName(), payload.message()));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.CallResponseS2CPayload.ID, (payload, context) ->
                CallClient.get().handle(payload));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            CallClient.get().reset();
            NotificationManager.get().reset();
            PhoneController.get().reset();
        }));
    }
}
