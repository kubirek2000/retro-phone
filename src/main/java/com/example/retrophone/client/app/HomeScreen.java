package com.example.retrophone.client.app;

import com.example.retrophone.client.ui.Icons;
import com.example.retrophone.client.ui.Ui;

import java.util.function.IntConsumer;

/** The icon grid. */
final class HomeScreen {
    static final String[] LABELS = {
            "Video", "SMS", "Camera", "Photos", "Snake", "Flappy",
            "Friends", "Notes", "Calc", "Clock", "Alerts", "Setup"};

    static void render(Ui ui, int x, int y, int w, int h, int selected, IntConsumer open) {
        int cellW = w / 3, cellH = h / 4;
        for (int i = 0; i < LABELS.length; i++) {
            int index = i;
            int cx = x + (i % 3) * cellW, cy = y + (i / 3) * cellH;
            if (i == selected) {
                ui.fill(cx + 1, cy + 1, cellW - 2, cellH - 2, 0xFF4C7BD9);
                ui.fill(cx + 2, cy + 2, cellW - 4, cellH - 4, ui.highlight());
            }
            Icons.draw(ui, i, cx + (cellW - 24) / 2, cy + 4, 2);
            ui.centered(LABELS[i], cx, cy + cellH - 10, cellW);
            ui.area(cx, cy, cellW, cellH, () -> open.accept(index));
        }
    }

    private HomeScreen() {}
}
