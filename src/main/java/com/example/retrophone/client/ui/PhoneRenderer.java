package com.example.retrophone.client.ui;

import com.example.retrophone.client.PhoneController;
import com.example.retrophone.client.app.App;
import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.notification.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Draws the brick phone in the bottom right corner and routes clicks to it. */
public final class PhoneRenderer {
    public static final int WIDTH = 140, HEIGHT = 264;
    public static final int SCREEN_X = 10, SCREEN_Y = 24, SCREEN_W = 120, SCREEN_H = 170;
    private static final int STATUS_H = 11;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private static final Ui UI = new Ui();
    private static float scale = 1f;
    private static int originX, originY;

    public static int screenX(int phoneX) { return originX + Math.round(phoneX * scale); }
    public static int screenY(int phoneY) { return originY + Math.round(phoneY * scale); }
    public static int scaled(int length) { return Math.round(length * scale); }

    public static void render(DrawContext context) {
        PhoneController phone = PhoneController.get();
        if (!phone.isOpen()) return;

        // Shrink on small windows or large GUI scales so the whole phone fits.
        scale = Math.min(1f, (context.getScaledWindowHeight() - 8f) / HEIGHT);
        originX = context.getScaledWindowWidth() - scaled(WIDTH) - 8;
        originY = context.getScaledWindowHeight() - scaled(HEIGHT) - 4;

        UI.begin(context, MinecraftClient.getInstance().textRenderer);
        App app = phone.apps().current();

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(originX, originY);
        context.getMatrices().scale(scale, scale);

        drawBody(phone);
        context.enableScissor(SCREEN_X, SCREEN_Y, SCREEN_X + SCREEN_W, SCREEN_Y + SCREEN_H);
        UI.fill(SCREEN_X, SCREEN_Y, SCREEN_W, SCREEN_H, UI.lcd());
        drawStatusBar(app);
        app.render(UI, SCREEN_X + 2, SCREEN_Y + STATUS_H + 1, SCREEN_W - 4, SCREEN_H - STATUS_H - 2);
        context.disableScissor();

        context.getMatrices().popMatrix();

        // Entity previews ignore GUI matrices, so they are drawn in real screen coordinates.
        app.renderUnscaled(context);
    }

    private static void drawBody(PhoneController phone) {
        boolean dark = PhoneData.get().darkTheme;
        int edge = dark ? 0xFF0B0B0D : 0xFF3C3F42;
        int body = dark ? 0xFF2C2E33 : 0xFF9A9DA0;
        int light = dark ? 0xFF55585F : 0xFFD0D2D4;

        UI.fill(104, -6, 14, 10, edge); // antenna
        UI.fill(2, 0, WIDTH - 4, HEIGHT, edge);
        UI.fill(0, 2, WIDTH, HEIGHT - 4, edge);
        UI.fill(3, 3, WIDTH - 6, HEIGHT - 6, light);
        UI.fill(5, 5, WIDTH - 8, HEIGHT - 8, body);
        UI.fill(SCREEN_X - 3, SCREEN_Y - 3, SCREEN_W + 6, SCREEN_H + 6, edge);
        for (int i = 0; i < 5; i++) UI.fill(52 + i * 8, 10, 4, 3, edge); // earpiece

        // Physical keys drive the current app, so everything works with the mouse alone.
        key("BACK", 10, 200, 36, () -> phone.apps().back());
        key("HOME", 52, 200, 36, () -> phone.apps().home());
        key("OK", 94, 200, 36, () -> press(GLFW.GLFW_KEY_ENTER));
        key("^", 52, 216, 36, () -> press(GLFW.GLFW_KEY_UP));
        key("<", 10, 231, 36, () -> press(GLFW.GLFW_KEY_LEFT));
        key(">", 94, 231, 36, () -> press(GLFW.GLFW_KEY_RIGHT));
        key("v", 52, 231, 36, () -> press(GLFW.GLFW_KEY_DOWN));

        String hint = phone.isInteracting() ? "PHONE MODE" : "GAME MODE";
        UI.context.drawText(UI.font, hint, (WIDTH - UI.font.getWidth(hint)) / 2, 249, edge, false);
    }

    private static void press(int key) {
        PhoneController.get().apps().current().onKey(key, 0);
    }

    private static void key(String label, int x, int y, int w, Runnable action) {
        UI.fill(x, y, w, 13, 0xFF2A2A2A);
        UI.fill(x + 1, y + 1, w - 2, 10, 0xFFE4E4DC);
        UI.context.drawText(UI.font, label, x + (w - UI.font.getWidth(label)) / 2, y + 2, 0xFF222222, false);
        UI.area(x, y, w, 13, action);
    }

    private static void drawStatusBar(App app) {
        int y = SCREEN_Y + 2;
        UI.text(LocalTime.now().format(CLOCK), SCREEN_X + 2, y);
        String right = switch (CallClient.get().state()) {
            case ACTIVE -> "IN CALL";
            case INCOMING -> "RING!";
            case DIALING -> "DIAL";
            default -> {
                int unread = NotificationManager.get().unreadCount();
                yield unread > 0 ? "(" + unread + ")" : "|||";
            }
        };
        UI.text(right, SCREEN_X + SCREEN_W - 2 - UI.font.getWidth(right), y);
        UI.centered(Ui.trim(UI.font, app.title(), 50), SCREEN_X, y, SCREEN_W);
        UI.fill(SCREEN_X, SCREEN_Y + STATUS_H - 1, SCREEN_W, 1, UI.ink());
    }

    public static void click(double mouseX, double mouseY) {
        UI.click((mouseX - originX) / scale, (mouseY - originY) / scale);
    }

    private PhoneRenderer() {}
}
