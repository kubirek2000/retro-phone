package com.example.retrophone.client.game;

import java.math.BigDecimal;
import java.math.MathContext;

/** Four-function calculator, evaluated left to right like a pocket calculator. */
public final class CalculatorEngine {
    private static final MathContext PRECISION = new MathContext(10);

    private String display = "0";
    private BigDecimal stored;
    private char operator;
    private boolean fresh = true;

    public String display() { return display; }

    public void press(char key) {
        if (key == 'C') {
            display = "0";
            stored = null;
            operator = 0;
            fresh = true;
        } else if (display.equals("Error")) {
            return;
        } else if (Character.isDigit(key)) {
            if (fresh || display.equals("0")) display = String.valueOf(key);
            else if (display.length() < 12) display += key;
            fresh = false;
        } else if (key == '.') {
            if (fresh) display = "0.";
            else if (!display.contains(".")) display += ".";
            fresh = false;
        } else if (key == '=') {
            evaluate();
            stored = null;
            operator = 0;
        } else if ("+-*/".indexOf(key) >= 0) {
            if (!fresh || stored == null) evaluate();
            if (!display.equals("Error")) stored = new BigDecimal(display);
            operator = key;
        }
    }

    private void evaluate() {
        fresh = true;
        if (stored == null || operator == 0) return;
        BigDecimal value = new BigDecimal(display);
        if (operator == '/' && value.signum() == 0) {
            display = "Error";
            return;
        }
        BigDecimal result = switch (operator) {
            case '+' -> stored.add(value, PRECISION);
            case '-' -> stored.subtract(value, PRECISION);
            case '*' -> stored.multiply(value, PRECISION);
            default -> stored.divide(value, PRECISION);
        };
        String plain = result.signum() == 0 ? "0" : result.stripTrailingZeros().toPlainString();
        display = plain.length() > 14 ? result.stripTrailingZeros().toString() : plain;
    }
}
