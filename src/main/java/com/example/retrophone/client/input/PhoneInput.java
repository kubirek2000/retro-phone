package com.example.retrophone.client.input;

import com.example.retrophone.client.PhoneController;
import com.example.retrophone.client.RetroPhoneClient;
import com.example.retrophone.client.video.Video;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

/**
 * Receives raw input from the mixins. A return value of true means "consumed, hide it from the game".
 * Key releases are never consumed, otherwise movement keys could get stuck.
 */
public final class PhoneInput {
    private static boolean active(long window) {
        MinecraftClient client = MinecraftClient.getInstance();
        return window == client.getWindow().getHandle() && client.player != null
                && client.currentScreen == null && client.getOverlay() == null && !client.options.hudHidden;
    }

    public static boolean onKey(long window, int action, KeyInput input) {
        if (action == GLFW.GLFW_RELEASE) return false;
        MinecraftClient game = MinecraftClient.getInstance();
        // The front camera needs the third-person-front view to keep showing your face; whatever
        // key the player has bound to "toggle perspective" (F5 by default) is swallowed while it
        // is on, so it cannot be changed away mid-call and left out of sync once the camera turns off.
        if (window == game.getWindow().getHandle() && Video.camera() == Video.Camera.FRONT
                && game.options.keyTogglePerspective.matchesKey(input)) {
            return true;
        }
        if (!active(window)) return false;
        PhoneController phone = PhoneController.get();
        boolean press = action == GLFW.GLFW_PRESS;
        boolean typing = phone.isTyping();

        // Handled here (not through wasPressed) so P does not also open vanilla Social Interactions.
        if (RetroPhoneClient.modeKey.matchesKey(input) && phone.isOpen()) {
            if (press) phone.toggleMode();
            return true;
        }
        if (RetroPhoneClient.toggleKey.matchesKey(input) && !typing) {
            if (press) phone.toggle();
            return true;
        }
        if (!phone.isInteracting()) return false;

        int key = input.key();
        // Function keys (screenshot, perspective, fullscreen) always reach the game.
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) return false;
        if (key == GLFW.GLFW_KEY_ESCAPE) return press && phone.apps().back();

        boolean used = phone.apps().current().onKey(key, input.modifiers());
        return used || typing;
    }

    public static boolean onChar(long window, CharInput input) {
        PhoneController phone = PhoneController.get();
        if (!active(window) || !phone.isTyping()) return false;
        phone.apps().current().onChar(input.codepoint());
        return true;
    }

    public static boolean onMouseButton(long window, int button, int action) {
        PhoneController phone = PhoneController.get();
        if (!active(window) || !phone.isInteracting()) return false;
        if (action == GLFW.GLFW_RELEASE) return false;
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            MinecraftClient client = MinecraftClient.getInstance();
            phone.click(client.mouse.getScaledX(client.getWindow()), client.mouse.getScaledY(client.getWindow()));
        }
        // Consume everything: vanilla would otherwise grab the cursor again on click.
        return true;
    }

    public static boolean onScroll(long window, double vertical) {
        PhoneController phone = PhoneController.get();
        if (!active(window) || !phone.isInteracting()) return false;
        phone.apps().current().onScroll(vertical);
        return true;
    }

    private PhoneInput() {}
}
