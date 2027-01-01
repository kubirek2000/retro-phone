package com.example.retrophone.client.app;

import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.game.FlappyGame;
import com.example.retrophone.client.notification.NotificationSounds;
import com.example.retrophone.client.ui.Ui;

import java.util.Random;

/** Click the screen, press Space or OK to flap. */
final class FlappyApp implements App {
    private static final int W = 114, H = 142;
    private FlappyGame game = create();

    private static FlappyGame create() { return new FlappyGame(W, H, new Random()); }

    @Override
    public String title() { return "FLAPPY"; }

    @Override
    public void onClose() { game = create(); }

    @Override
    public void tick() {
        if (game.isOver()) return;
        int before = game.score();
        game.step();
        if (game.score() > before) NotificationSounds.beep(1.6f);
        if (game.score() > PhoneData.get().flappyHigh) PhoneData.get().flappyHigh = game.score();
        if (game.isOver()) {
            PhoneData.save();
            NotificationSounds.beep(0.6f);
        }
    }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        ui.text("Score " + game.score(), x + 1, y + 1);
        String best = "Best " + PhoneData.get().flappyHigh;
        ui.text(best, x + w - ui.font.getWidth(best), y + 1);

        int left = x + (w - W) / 2, top = y + 12;
        ui.fill(left, top, W, H, 0xFF7EC8F0);
        ui.fill(left, top + H - 2, W, 3, 0xFF8A6A35);
        ui.context.enableScissor(left, top, left + W, top + H);
        for (FlappyGame.Pipe pipe : game.pipes()) {
            ui.fill(left + pipe.x, top, FlappyGame.PIPE_WIDTH, pipe.gapTop, 0xFF3FA548);
            int bottom = pipe.gapTop + FlappyGame.GAP;
            ui.fill(left + pipe.x, top + bottom, FlappyGame.PIPE_WIDTH, H - bottom, 0xFF3FA548);
        }
        int bx = left + FlappyGame.BIRD_X, by = top + game.birdY();
        ui.fill(bx, by, FlappyGame.BIRD_SIZE, FlappyGame.BIRD_SIZE, 0xFFFFD23F);
        ui.fill(bx + 3, by + 1, 2, 2, 0xFF1B1B22);
        ui.fill(bx + 5, by + 3, 3, 2, 0xFFF28C28);
        ui.context.disableScissor();

        ui.area(left, top, W, H, this::flap);
        if (!game.isStarted()) ui.centered("Space / click", x, top + 20, w);
        if (game.isOver()) ui.button("Restart", left + 24, top + 60, W - 48, 16, () -> game = create());
    }

    private void flap() {
        if (!game.isOver()) game.flap();
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (key != Keys.SPACE && key != Keys.ENTER && key != Keys.UP) return false;
        if (game.isOver()) game = create();
        else game.flap();
        return true;
    }
}
