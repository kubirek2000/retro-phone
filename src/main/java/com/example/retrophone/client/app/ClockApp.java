package com.example.retrophone.client.app;

import com.example.retrophone.client.ui.Ui;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Real time plus a stopwatch that keeps running while other apps are open. */
final class ClockApp implements App {
    private long startedAt;
    private long accumulated;
    private boolean running;

    @Override
    public String title() { return "CLOCK"; }

    private long elapsedMs() {
        return (accumulated + (running ? System.nanoTime() - startedAt : 0)) / 1_000_000;
    }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        ui.centered(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")), x, y + 12, w);
        ui.centered(LocalDate.now().toString(), x, y + 26, w);
        ui.fill(x, y + 44, w, 1, ui.ink());
        ui.centered("STOPWATCH", x, y + 56, w);
        long ms = elapsedMs();
        ui.centered(String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10), x, y + 74, w);
        ui.button(running ? "Stop" : "Start", x + 4, y + 96, w / 2 - 8, 18, this::toggle);
        ui.button("Reset", x + w / 2 + 4, y + 96, w / 2 - 8, 18, () -> {
            running = false;
            accumulated = 0;
        });
    }

    private void toggle() {
        if (running) accumulated += System.nanoTime() - startedAt;
        else startedAt = System.nanoTime();
        running = !running;
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (key != Keys.ENTER) return false;
        toggle();
        return true;
    }
}
