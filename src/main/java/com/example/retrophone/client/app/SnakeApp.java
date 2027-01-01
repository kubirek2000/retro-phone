package com.example.retrophone.client.app;

import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.game.SnakeGame;
import com.example.retrophone.client.notification.NotificationManager;
import com.example.retrophone.client.notification.NotificationSounds;
import com.example.retrophone.client.ui.Ui;

import java.util.Random;

/** Arrow keys or the phone's d-pad steer; WASD keeps moving your character. */
final class SnakeApp implements App {
    private static final int COLS = 19, ROWS = 22, CELL = 6, MOVE_EVERY = 3;
    private SnakeGame game = create();
    private boolean running;
    private int ticks;
    private int recordAtStart = -1;

    private static SnakeGame create() { return new SnakeGame(COLS, ROWS, new Random()); }

    @Override
    public String title() { return "SNAKE"; }

    // Full attention while playing: the phone takes over the screen and other input is blocked.
    @Override
    public boolean focusMode() { return true; }

    @Override
    public void onClose() { running = false; }

    @Override
    public void tick() {
        if (!running || ++ticks % MOVE_EVERY != 0) return;
        int before = game.score();
        game.step();
        if (game.score() > before) NotificationSounds.beep(1.6f);
        if (game.score() > PhoneData.get().snakeHigh) PhoneData.get().snakeHigh = game.score();
        if (game.isOver()) {
            running = false;
            PhoneData.save();
            NotificationSounds.beep(0.6f);
            if (game.score() > recordAtStart) {
                NotificationManager.get().notifySystem("Snake", "New high score: " + game.score());
            }
        }
    }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        ui.text("Score " + game.score(), x + 1, y + 1);
        String best = "Best " + PhoneData.get().snakeHigh;
        ui.text(best, x + w - ui.font.getWidth(best), y + 1);

        int left = x + (w - COLS * CELL) / 2, top = y + 12;
        ui.fill(left - 1, top - 1, COLS * CELL + 2, ROWS * CELL + 2, ui.ink());
        ui.fill(left, top, COLS * CELL, ROWS * CELL, 0xFF17301F);
        for (int cell : game.body()) {
            ui.fill(left + cell % COLS * CELL, top + cell / COLS * CELL, CELL - 1, CELL - 1, cell == game.head() ? 0xFFB6F75A : 0xFF3DBE5B);
        }
        ui.fill(left + game.food() % COLS * CELL + 1, top + game.food() / COLS * CELL + 1, 3, 3, 0xFFFF5A4D);

        if (!running) {
            ui.button(game.isOver() ? "Game over - again" : "Start", left + 4, top + 56, COLS * CELL - 8, 16,
                    this::start);
        }
    }

    private void start() {
        if (game.isOver()) game = create();
        recordAtStart = PhoneData.get().snakeHigh;
        running = true;
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        switch (key) {
            case Keys.UP -> game.steer(0, -1);
            case Keys.DOWN -> game.steer(0, 1);
            case Keys.LEFT -> game.steer(-1, 0);
            case Keys.RIGHT -> game.steer(1, 0);
            case Keys.ENTER -> { if (!running) start(); }
            default -> { return false; }
        }
        return true;
    }
}
