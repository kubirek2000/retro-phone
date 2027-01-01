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

    void begin(DrawContext context, TextRenderer font) {
        this.context = context;
        this.font = font;
        hits.clear();
    }

    boolean click(double x, double y) {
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

    // LCD colours depend on the theme.
    public int lcd() { return PhoneData.get().darkTheme ? 0xFF101820 : 0xFF9EAD86; }
    public int ink() { return PhoneData.get().darkTheme ? 0xFF7CFFB2 : 0xFF1F2A14; }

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
        fill(x, y, w, h, ink());
        fill(x + 1, y + 1, w - 2, h - 2, lcd());
        centered(trim(font, label, w - 2), x, y + (h - 7) / 2, w);
        area(x, y, w, h, action);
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
