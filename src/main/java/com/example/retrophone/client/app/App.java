package com.example.retrophone.client.app;

import com.example.retrophone.client.ui.Ui;
import net.minecraft.client.gui.DrawContext;

/** One phone application. Only the visible app is rendered, ticked and given input. */
public interface App {
    String title();

    /** Draw inside the given LCD rectangle (phone coordinates). */
    void render(Ui ui, int x, int y, int w, int h);

    /** For things that must ignore the phone's scaling (3D entity preview). */
    default void renderUnscaled(DrawContext context) {}

    default void tick() {}

    default void onOpen() {}

    default void onClose() {}

    /** @return true if the key was used and must not reach the game. */
    default boolean onKey(int key, int modifiers) { return false; }

    default void onChar(int codepoint) {}

    default void onScroll(double amount) {}

    /** @return true if the app went one step back internally. */
    default boolean onBack() { return false; }

    /** While true, the keyboard belongs to the phone. */
    default boolean isTyping() { return false; }

    /**
     * While true, the phone is shown large and centred with the world dimmed behind it, and all
     * other input (moving, other apps, the pause menu) is blocked until the player leaves this app.
     */
    default boolean focusMode() { return false; }
}
