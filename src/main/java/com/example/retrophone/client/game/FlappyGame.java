package com.example.retrophone.client.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Flappy Bird physics at 20 steps per second, with no Minecraft dependencies. */
public final class FlappyGame {
    public static final int BIRD_X = 24, BIRD_SIZE = 6, PIPE_WIDTH = 14, GAP = 46, SPACING = 62;

    public static final class Pipe {
        public int x;
        public final int gapTop;
        private boolean passed;

        Pipe(int x, int gapTop) {
            this.x = x;
            this.gapTop = gapTop;
        }
    }

    public final int width, height;
    private final Random random;
    private final List<Pipe> pipes = new ArrayList<>();
    private float birdY, velocity;
    private int score;
    private boolean started, over;

    public FlappyGame(int width, int height, Random random) {
        this.width = width;
        this.height = height;
        this.random = random;
        birdY = height / 2f;
    }

    public List<Pipe> pipes() { return pipes; }
    public int birdY() { return Math.round(birdY); }
    public int score() { return score; }
    public boolean isStarted() { return started; }
    public boolean isOver() { return over; }

    public void flap() {
        if (over) return;
        started = true;
        velocity = -3.4f;
    }

    public void step() {
        if (!started || over) return;
        velocity = Math.min(velocity + 0.6f, 5f);
        birdY += velocity;

        for (Pipe pipe : pipes) pipe.x -= 2;
        pipes.removeIf(p -> p.x + PIPE_WIDTH < 0);
        if (pipes.isEmpty() || pipes.getLast().x < width - SPACING) {
            pipes.add(new Pipe(width, 12 + random.nextInt(Math.max(1, height - GAP - 24))));
        }

        if (birdY < 0 || birdY + BIRD_SIZE > height) over = true;
        for (Pipe pipe : pipes) {
            boolean overlapsX = BIRD_X + BIRD_SIZE > pipe.x && BIRD_X < pipe.x + PIPE_WIDTH;
            if (overlapsX && (birdY < pipe.gapTop || birdY + BIRD_SIZE > pipe.gapTop + GAP)) over = true;
            if (!over && !pipe.passed && pipe.x + PIPE_WIDTH < BIRD_X) {
                pipe.passed = true;
                score++;
            }
        }
    }
}
