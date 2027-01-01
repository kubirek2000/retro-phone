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
    /** True while a focus-mode app (e.g. a game) has taken over the screen and input. */
    public boolean isFocused() { return isInteracting() && apps.current().focusMode(); }

    public void toggle() {
        if (open) {
            // During a call the screen stays up so you can keep an eye on it (and reach the camera/
            // hang-up buttons); P just lets go of the mouse instead of hiding the phone entirely.
            if (CallClient.get().state() != CallClient.State.IDLE) {
                setInteraction(!interaction);
            } else {
                close();
            }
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
        // While typing, or while a focus-mode app owns the screen, movement must not sneak through.
        if ((isTyping() || isFocused()) && client.currentScreen == null) KeyBinding.unpressAll();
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
