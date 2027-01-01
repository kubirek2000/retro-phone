package com.example.retrophone.client;

import com.example.retrophone.client.app.AppManager;
import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.notification.NotificationRenderer;
import com.example.retrophone.client.ui.PhoneRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

/** Open/closed state, the two control modes, and the app manager. */
public final class PhoneController {
    private static final PhoneController INSTANCE = new PhoneController();

    private final AppManager apps = new AppManager();
    private boolean open;
    /** true = cursor visible and the phone receives input; false = normal game control. */
    private boolean interaction;

    public static PhoneController get() { return INSTANCE; }

    public AppManager apps() { return apps; }
    public boolean isOpen() { return open; }
    public boolean isInteracting() { return open && interaction; }
    public boolean isTyping() { return isInteracting() && apps.current().isTyping(); }

    public void toggle() {
        if (open) {
            close();
        } else {
            open = true;
            setInteraction(true);
            if (CallClient.get().isRinging()) apps.open(AppManager.CALL);
        }
    }

    public void close() {
        setInteraction(false);
        open = false;
    }

    public void toggleMode() {
        if (open) setInteraction(!interaction);
    }

    private void setInteraction(boolean value) {
        interaction = value;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null) return;
        if (value) {
            // Release held attack/use so the player does not keep mining while clicking the phone.
            client.options.attackKey.setPressed(false);
            client.options.useKey.setPressed(false);
            client.mouse.unlockCursor();
        } else {
            client.mouse.lockCursor();
        }
    }

    public void tick(MinecraftClient client) {
        if (!open) return;
        // Closing a vanilla screen grabs the cursor again; take it back.
        if (interaction && client.currentScreen == null && client.mouse.isCursorLocked()) {
            client.mouse.unlockCursor();
        }
        // While typing, held movement keys must not stay pressed.
        if (isTyping() && client.currentScreen == null) KeyBinding.unpressAll();
        apps.current().tick();
    }

    public void click(double mouseX, double mouseY) {
        if (NotificationRenderer.click(mouseX, mouseY)) return;
        PhoneRenderer.click(mouseX, mouseY);
    }

    /** Called when leaving a world. */
    public void reset() {
        open = false;
        interaction = false;
        apps.home();
    }
}
