package com.example.retrophone.client.ui;

import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.notification.NotificationSounds;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Tiny immediate-mode toolkit in phone coordinates. Every frame, drawing a button also registers
 * its click area, so what you see is always what you can click. All colours are ARGB.
 */
public final class Ui {
    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private final List<Hit> hits = new ArrayList<>();
    public DrawContext context;
    public TextRenderer font;

    public void begin(DrawContext context, TextRenderer font) {
        this.context = context;
        this.font = font;
        hits.clear();
    }

    public boolean click(double x, double y) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x >= h.x && x < h.x + h.w && y >= h.y && y < h.y + h.h) {
                NotificationSounds.click();
                h.action.run();
                return true;
            }
        }
        return false;
    }

    // Screen colours depend on the theme.
    public int lcd() { return PhoneData.get().darkTheme ? 0xFF141A2A : 0xFFE9EEF6; }
    public int ink() { return PhoneData.get().darkTheme ? 0xFFE6ECFF : 0xFF1C2333; }
    public int highlight() { return PhoneData.get().darkTheme ? 0xFF2B3A5E : 0xFFCBDAF5; }

    public static final int BLUE = 0xFF4C7BD9, GREEN = 0xFF2F9E4F, RED = 0xFFC8453F;

    public void fill(int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + h, color);
    }

    public void text(String value, int x, int y) {
        context.drawText(font, value, x, y, ink(), false);
    }

    public void centered(String value, int x, int y, int w) {
        text(value, x + (w - font.getWidth(value)) / 2, y);
    }

    public void area(int x, int y, int w, int h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    public void button(String label, int x, int y, int w, int h, Runnable action) {
        button(label, x, y, w, h, BLUE, action);
    }

    /** Raised coloured button with white text. */
    public void button(String label, int x, int y, int w, int h, int color, Runnable action) {
        fill(x + 1, y, w - 2, h, 0xFF10131C);
        fill(x, y + 1, w, h - 2, 0xFF10131C);
        fill(x + 1, y + 1, w - 2, h - 2, color);
        fill(x + 2, y + 1, w - 4, 1, 0x66FFFFFF);
        fill(x + 2, y + h - 2, w - 4, 1, 0x55000000);
        String text = trim(font, label, w - 2);
        context.drawText(font, text, x + (w - font.getWidth(text)) / 2, y + (h - 7) / 2, 0xFFFFFFFF, true);
        area(x, y, w, h, action);
    }

    /** Coloured square with the first letter, plus a dot that shows whether the contact is online. */
    public void avatar(String name, boolean online, int x, int y, int size) {
        int[] colors = {0xFF7B5CD6, 0xFF2E8FA3, 0xFFD2693C, 0xFF4F8A3C, 0xFFB8487E, 0xFF4C6BD0};
        fill(x, y, size, size, colors[Math.floorMod(name.hashCode(), colors.length)]);
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        context.drawText(font, letter, x + (size - font.getWidth(letter)) / 2, y + (size - 7) / 2, 0xFFFFFFFF, false);
        int dot = Math.max(3, size / 5);
        fill(x + size - dot, y + size - dot, dot, dot, online ? 0xFF35E065 : 0xFF777777);
    }

    /** Filled circle of the given diameter, centred at (cx, cy). Cheap midpoint approximation. */
    public void circle(int cx, int cy, int diameter, int color) {
        int r = diameter / 2;
        for (int row = 0; row < diameter; row++) {
            double dy = row + 0.5 - r;
            int half = (int) Math.round(Math.sqrt(Math.max(0, (double) r * r - dy * dy)));
            if (half > 0) fill(cx - half, cy - r + row, half * 2, 1, color);
        }
    }

    /** Big round avatar for FaceTime/Messenger-style call screens: circle, initial, online dot. */
    public void circleAvatar(String name, boolean online, int cx, int cy, int diameter) {
        int[] colors = {0xFF7B5CD6, 0xFF2E8FA3, 0xFFD2693C, 0xFF4F8A3C, 0xFFB8487E, 0xFF4C6BD0};
        circle(cx, cy, diameter, colors[Math.floorMod(name.hashCode(), colors.length)]);
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        context.drawText(font, letter, cx - font.getWidth(letter) / 2, cy - 3, 0xFFFFFFFF, true);
        int dot = Math.max(4, diameter / 7), r = diameter / 2;
        circle(cx + r - dot / 2, cy + r - dot / 2, dot, online ? 0xFF35E065 : 0xFF777777);
    }

    /** Stepped-corner rounded rectangle - cheap at phone resolution, used for glass panels and chat bubbles. */
    public void roundedRect(int x, int y, int w, int h, int color) {
        if (w < 6 || h < 6) { fill(x, y, w, h, color); return; }
        fill(x + 2, y, w - 4, h, color);
        fill(x + 1, y + 1, w - 2, h - 2, color);
        fill(x, y + 2, w, h - 4, color);
    }

    /** Translucent dark panel with a faint top highlight - the "glass" background behind calls and banners. */
    public void glass(int x, int y, int w, int h) {
        roundedRect(x, y, w, h, 0xCC10131C);
        fill(x + 3, y, w - 6, 1, 0x33FFFFFF);
    }

    public static String trim(TextRenderer font, String value, int width) {
        if (font.getWidth(value) <= width) return value;
        return font.trimToWidth(value, width - font.getWidth("..")) + "..";
    }

    /** Greedy word wrap that also breaks words longer than a line. */
    public List<String> wrap(String value, int width) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : value.split("\n", -1)) {
            String rest = paragraph;
            while (font.getWidth(rest) > width) {
                int cut = Math.max(1, font.trimToWidth(rest, width).length());
                int space = rest.lastIndexOf(' ', cut);
                if (space > 0) cut = space;
                lines.add(rest.substring(0, cut));
                rest = rest.substring(cut).stripLeading();
            }
            lines.add(rest);
        }
        return lines;
    }
}
