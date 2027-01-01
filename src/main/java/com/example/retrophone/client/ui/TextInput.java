package com.example.retrophone.client.ui;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/** Minimal text buffer for the phone (append and delete at the end). */
public final class TextInput {
    private final StringBuilder value = new StringBuilder();
    private final int max;
    public boolean focused;

    public TextInput(int max) { this.max = max; }

    public String value() { return value.toString(); }

    public void set(String text) {
        value.setLength(0);
        append(text);
    }

    private void append(String text) {
        text.codePoints().forEach(this::type);
    }

    public void type(int codepoint) {
        if (codepoint == '\u00a7' || (Character.isISOControl(codepoint) && codepoint != '\n')) return;
        if (value.length() + Character.charCount(codepoint) <= max) value.appendCodePoint(codepoint);
    }

    /** @return true for keys that edit the buffer. */
    public boolean key(int key, int modifiers) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && !value.isEmpty()) {
            value.setLength(value.offsetByCodePoints(value.length(), -1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_V && (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0) {
            append(MinecraftClient.getInstance().keyboard.getClipboard());
            return true;
        }
        return false;
    }
}
