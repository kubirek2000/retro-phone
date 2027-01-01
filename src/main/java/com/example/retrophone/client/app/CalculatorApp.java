package com.example.retrophone.client.app;

import com.example.retrophone.client.game.CalculatorEngine;
import com.example.retrophone.client.ui.Ui;
import org.lwjgl.glfw.GLFW;

final class CalculatorApp implements App {
    private static final String KEYS = "789/456*123-C0.+";
    private final CalculatorEngine engine = new CalculatorEngine();

    @Override
    public String title() { return "CALC"; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        ui.text(engine.display(), x + w - 4 - ui.font.getWidth(engine.display()), y + 8);
        ui.fill(x, y + 20, w, 1, ui.ink());
        int cellW = w / 4;
        for (int i = 0; i < KEYS.length(); i++) {
            char key = KEYS.charAt(i);
            ui.button(String.valueOf(key), x + (i % 4) * cellW + 1, y + 26 + (i / 4) * 22, cellW - 2, 20,
                    Character.isDigit(key) || key == '.' ? 0xFF555E70 : key == 'C' ? Ui.RED : 0xFFD98A2B,
                    () -> engine.press(key));
        }
        ui.button("=", x + 1, y + 26 + 4 * 22, w - 2, 20, Ui.GREEN, () -> engine.press('='));
    }

    /** Numeric keypad and the main number row. Other keys pass through to the game. */
    @Override
    public boolean onKey(int key, int modifiers) {
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        char pressed = 0;
        if (shift && key == GLFW.GLFW_KEY_8) pressed = '*';
        else if (shift && key == GLFW.GLFW_KEY_EQUAL) pressed = '+';
        else if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) pressed = (char) ('0' + key - GLFW.GLFW_KEY_0);
        else if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
            pressed = (char) ('0' + key - GLFW.GLFW_KEY_KP_0);
        } else if (key == GLFW.GLFW_KEY_KP_ADD) pressed = '+';
        else if (key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_KP_SUBTRACT) pressed = '-';
        else if (key == GLFW.GLFW_KEY_KP_MULTIPLY) pressed = '*';
        else if (key == GLFW.GLFW_KEY_SLASH || key == GLFW.GLFW_KEY_KP_DIVIDE) pressed = '/';
        else if (key == GLFW.GLFW_KEY_PERIOD || key == GLFW.GLFW_KEY_KP_DECIMAL) pressed = '.';
        else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER
                || key == GLFW.GLFW_KEY_EQUAL) pressed = '=';
        else if (key == GLFW.GLFW_KEY_BACKSPACE) pressed = 'C';
        if (pressed == 0) return false;
        engine.press(pressed);
        return true;
    }
}
