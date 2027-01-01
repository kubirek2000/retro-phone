package com.example.retrophone.client.notification;

import com.example.retrophone.client.PhoneController;
import com.example.retrophone.client.app.AppManager;
import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.ui.CallControls;
import com.example.retrophone.client.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Heads-up banner at the top of the screen - works whether the phone is open or closed.
 * Incoming calls get a wider, FaceTime-style banner with round accept/decline buttons;
 * everything else gets the plain title/body banner. Both slide in and back out.
 */
public final class NotificationRenderer {
    private static final int WIDTH = 180, HEIGHT = 36, MARGIN = 8, TOP = 20;
    private static final int CALL_WIDTH = 210, CALL_HEIGHT = 50;
    private static final long ANIM_MS = 250;

    private static final Ui UI = new Ui();

    public static void render(DrawContext context) {
        PhoneNotification banner = NotificationManager.get().banner();
        if (banner == null) return;

        UI.begin(context, MinecraftClient.getInstance().textRenderer);
        if (banner.type() == NotificationType.INCOMING_CALL) {
            renderCallBanner(context, banner);
        } else {
            renderPlainBanner(context, banner);
        }
    }

    private static void renderPlainBanner(DrawContext context, PhoneNotification banner) {
        int x = context.getScaledWindowWidth() - WIDTH - MARGIN;
        int y = animatedY(HEIGHT);

        UI.fill(x - 1, y - 1, WIDTH + 2, HEIGHT + 2, 0xFF777777);
        UI.roundedRect(x, y, WIDTH, HEIGHT, 0xF0202020);
        UI.fill(x + 2, y + 2, 3, HEIGHT - 4, banner.accent());
        context.drawText(UI.font, banner.title(), x + 10, y + 6, 0xFFFFFFFF, false);
        context.drawText(UI.font, Ui.trim(UI.font, banner.body(), WIDTH - 16), x + 10, y + 18, 0xFFCCCCCC, false);
        int bar = (int) ((WIDTH - 9) * NotificationManager.get().progress());
        UI.fill(x + 7, y + HEIGHT - 4, bar, 2, banner.accent());

        UI.area(x, y, WIDTH, HEIGHT, () -> {
            banner.markRead();
            NotificationManager.get().dismiss();
            AppManager.openFor(PhoneController.get().apps(), banner);
        });
    }

    /** Mini avatar, caller name, status, and big green/red circular answer buttons. */
    private static void renderCallBanner(DrawContext context, PhoneNotification banner) {
        int x = (context.getScaledWindowWidth() - CALL_WIDTH) / 2;
        int y = animatedY(CALL_HEIGHT);
        String caller = callerName();

        UI.glass(x, y, CALL_WIDTH, CALL_HEIGHT);
        UI.fill(x, y, 3, CALL_HEIGHT, Ui.GREEN);
        UI.circleAvatar(caller, true, x + 24, y + CALL_HEIGHT / 2, 26);
        context.drawText(UI.font, Ui.trim(UI.font, caller, 90), x + 44, y + 14, 0xFFFFFFFF, true);
        context.drawText(UI.font, "Incoming call...", x + 44, y + 25, 0xFFBFC6D6, false);

        CallClient call = CallClient.get();
        int declineCx = x + CALL_WIDTH - 54, acceptCx = x + CALL_WIDTH - 24, cy = y + CALL_HEIGHT / 2 - 10;
        CallControls.round(UI, CallControls.HANG_UP, "", declineCx, cy, Ui.RED, () -> {
            call.answer(false);
            NotificationManager.get().dismiss();
        });
        CallControls.round(UI, CallControls.ACCEPT, "", acceptCx, cy, Ui.GREEN, () -> {
            call.answer(true);
            banner.markRead();
            NotificationManager.get().dismiss();
            PhoneController.get().apps().open(AppManager.CALL);
        });
    }

    private static String callerName() {
        CallClient call = CallClient.get();
        return call.peer() != null ? call.peer().name() : "Unknown";
    }

    /** Slides down from off-screen on arrival, and back up just before it is dismissed. */
    private static int animatedY(int height) {
        long elapsed = NotificationManager.get().elapsedMs();
        long remaining = NotificationManager.get().durationMs() - elapsed;
        float t = 1f;
        if (elapsed < ANIM_MS) t = elapsed / (float) ANIM_MS;
        else if (remaining < ANIM_MS) t = Math.max(0f, remaining / (float) ANIM_MS);
        t = Math.clamp(t, 0f, 1f);
        int hiddenY = -height - 4;
        return Math.round(hiddenY + (TOP - hiddenY) * t);
    }

    /** @return true if the click landed on the banner (and so must not reach the phone/game behind it). */
    public static boolean click(double mouseX, double mouseY) {
        if (NotificationManager.get().banner() == null) return false;
        return UI.click(mouseX, mouseY);
    }

    private NotificationRenderer() {}
}
