package com.example.retrophone.client.notification;

import com.example.retrophone.client.PhoneController;
import com.example.retrophone.client.app.AppManager;
import com.example.retrophone.client.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Banner in the top right corner. Clickable while the cursor is visible. */
public final class NotificationRenderer {
    private static final int WIDTH = 180, HEIGHT = 36, MARGIN = 8, TOP = 20;

    public static void render(DrawContext context) {
        PhoneNotification banner = NotificationManager.get().banner();
        if (banner == null) return;

        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int x = context.getScaledWindowWidth() - WIDTH - MARGIN;
        context.fill(x - 1, TOP - 1, x + WIDTH + 1, TOP + HEIGHT + 1, 0xFF777777);
        context.fill(x, TOP, x + WIDTH, TOP + HEIGHT, 0xF0202020);
        context.fill(x + 2, TOP + 2, x + 5, TOP + HEIGHT - 2, banner.accent());
        context.drawText(font, banner.title(), x + 10, TOP + 6, 0xFFFFFFFF, false);
        context.drawText(font, Ui.trim(font, banner.body(), WIDTH - 16), x + 10, TOP + 18, 0xFFCCCCCC, false);
        int bar = (int) ((WIDTH - 9) * NotificationManager.get().progress());
        context.fill(x + 7, TOP + HEIGHT - 4, x + 7 + bar, TOP + HEIGHT - 2, banner.accent());
    }

    /** Opens the matching app. @return true if the click landed on the banner. */
    public static boolean click(double mouseX, double mouseY) {
        PhoneNotification banner = NotificationManager.get().banner();
        if (banner == null) return false;
        int x = MinecraftClient.getInstance().getWindow().getScaledWidth() - WIDTH - MARGIN;
        if (mouseX < x || mouseX >= x + WIDTH || mouseY < TOP || mouseY >= TOP + HEIGHT) return false;

        banner.markRead();
        NotificationManager.get().dismiss();
        AppManager.openFor(PhoneController.get().apps(), banner);
        return true;
    }

    private NotificationRenderer() {}
}
