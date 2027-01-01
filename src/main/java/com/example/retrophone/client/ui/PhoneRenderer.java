package com.example.retrophone.client.ui;

import com.example.retrophone.client.PhoneController;
import com.example.retrophone.client.app.App;
import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.notification.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Draws the smartphone in the bottom right corner and routes clicks to it. */
public final class PhoneRenderer {
    public static final int WIDTH = 140, HEIGHT = 256;
    public static final int SCREEN_X = 5, SCREEN_Y = 5, SCREEN_W = 130, SCREEN_H = 231;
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
        App app = phone.apps().current();
        boolean focus = phone.isFocused();

        int winW = context.getScaledWindowWidth(), winH = context.getScaledWindowHeight();
        if (focus) {
            // Dim the world behind a focused app (e.g. a game) so attention stays on the phone.
            context.fill(0, 0, winW, winH, 0x9A000000);
            scale = Math.max(1f, Math.min((winW - 16f) / WIDTH, (winH - 16f) / HEIGHT) * 0.92f);
            originX = (winW - scaled(WIDTH)) / 2;
            originY = (winH - scaled(HEIGHT)) / 2;
        } else {
            // Shrink on small windows or large GUI scales so the whole phone fits.
            scale = Math.min(1f, (winH - 8f) / HEIGHT);
            originX = winW - scaled(WIDTH) - 8;
            originY = winH - scaled(HEIGHT) - 4;
        }

        UI.begin(context, MinecraftClient.getInstance().textRenderer);

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(originX, originY);
        context.getMatrices().scale(scale, scale);

        drawBody(phone);
        context.enableScissor(SCREEN_X, SCREEN_Y, SCREEN_X + SCREEN_W, SCREEN_Y + SCREEN_H);
        UI.fill(SCREEN_X, SCREEN_Y, SCREEN_W, SCREEN_H, UI.lcd());
        drawStatusBar(app);
        app.render(UI, SCREEN_X + 2, SCREEN_Y + STATUS_H + 1, SCREEN_W - 4, SCREEN_H - STATUS_H - 2);
        context.disableScissor();
        if (focus) closeButton(phone);

        context.getMatrices().popMatrix();

        // Entity previews ignore GUI matrices, so they are drawn in real screen coordinates.
        app.renderUnscaled(context);
    }

    /** "Exit" button above the phone while a focused app (e.g. a game) is taking over the screen. */
    private static void closeButton(PhoneController phone) {
        int w = 40, h = 16, bx = WIDTH - w, by = -20;
        UI.roundedRect(bx, by, w, h, 0xFFC8453F);
        String label = "Exit";
        UI.context.drawText(UI.font, label, bx + (w - UI.font.getWidth(label)) / 2, by + 4, 0xFFFFFFFF, true);
        UI.area(bx, by, w, h, () -> phone.apps().home());
    }

    private static void drawBody(PhoneController phone) {
        int frame = 0xFF0C0D11;
        int rim = PhoneData.get().darkTheme ? 0xFF3A3D48 : 0xFFB9BEC8;

        rounded(0, 0, WIDTH, HEIGHT, rim);
        rounded(1, 1, WIDTH - 2, HEIGHT - 2, frame);
        UI.fill(-2, 50, 2, 24, rim); // volume keys
        UI.fill(WIDTH, 66, 2, 30, rim); // power key

        // Navigation bar: back, home, and a dot that shows who has the mouse.
        int y = SCREEN_Y + SCREEN_H + 3;
        UI.context.drawText(UI.font, "<", 28, y + 3, 0xFFE8EAF0, false);
        UI.area(14, y, 36, 14, () -> phone.apps().back());
        UI.fill(56, y + 5, 28, 3, 0xFFE8EAF0);
        UI.area(50, y, 40, 14, () -> phone.apps().home());
        UI.fill(110, y + 4, 5, 5, phone.isInteracting() ? 0xFF35E065 : 0xFF6A6E78);
    }

    private static void rounded(int x, int y, int w, int h, int color) {
        UI.fill(x + 6, y, w - 12, h, color);
        UI.fill(x + 3, y + 1, w - 6, h - 2, color);
        UI.fill(x + 1, y + 3, w - 2, h - 6, color);
        UI.fill(x, y + 6, w, h - 12, color);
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
