package com.example.retrophone.client.game;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/** Snake rules with no Minecraft dependencies. Cells are encoded as y * width + x. */
public final class SnakeGame {
    public final int width, height;
    private final Random random;
    private final Deque<Integer> body = new ArrayDeque<>();
    private int dx = 1, dy = 0, nextDx = 1, nextDy = 0;
    private int food;
    private int score;
    private boolean over;

    public SnakeGame(int width, int height, Random random) {
        this.width = width;
        this.height = height;
        this.random = random;
        int y = height / 2;
        for (int x = 2; x <= 4; x++) body.addFirst(y * width + x);
        placeFood();
    }

    public Iterable<Integer> body() { return body; }
    public int length() { return body.size(); }
    public int head() { return body.getFirst(); }
    public int food() { return food; }
    public int score() { return score; }
    public boolean isOver() { return over; }

    /** Reversing into yourself is ignored. */
    public void steer(int x, int y) {
        if (x == -dx && y == -dy) return;
        nextDx = x;
        nextDy = y;
    }

    public void step() {
        if (over) return;
        dx = nextDx;
        dy = nextDy;
        int x = head() % width + dx, y = head() / width + dy;
        if (x < 0 || y < 0 || x >= width || y >= height) {
            over = true;
            return;
        }
        int cell = y * width + x;
        boolean eating = cell == food;
        if (!eating) body.removeLast(); // the tail moves first, so chasing it is legal
        if (body.contains(cell)) {
            over = true;
            return;
        }
        body.addFirst(cell);
        if (eating) {
            score++;
            placeFood();
        }
    }

    private void placeFood() {
        int free = width * height - body.size();
        if (free == 0) {
            over = true;
            return;
        }
        int skip = random.nextInt(free);
        for (int cell = 0; cell < width * height; cell++) {
            if (!body.contains(cell) && skip-- == 0) {
                food = cell;
                return;
            }
        }
    }
}
