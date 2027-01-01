package com.example.retrophone.client.app;

import com.example.retrophone.client.data.PhotoStore;
import com.example.retrophone.client.notification.NotificationSounds;
import com.example.retrophone.client.ui.PhoneRenderer;
import com.example.retrophone.client.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;

/** Selfie camera: a live 3D bust of the local player, turned by a selectable angle. */
final class CameraApp implements App {
    private int angle = 20;
    // Viewfinder in phone coordinates, remembered for the unscaled 3D pass and for capture.
    private int viewX, viewY, viewW, viewH;

    @Override
    public String title() { return "CAMERA"; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        viewX = x + 4;
        viewY = y + 4;
        viewW = w - 8;
        viewH = h - 30;
        ui.fill(viewX - 1, viewY - 1, viewW + 2, viewH + 2, ui.ink());
        ui.fill(viewX, viewY, viewW, viewH, 0xFF6FA8DC);
        ui.button("<", x + 4, y + h - 20, 20, 16, () -> turn(-10));
        ui.button("Take Photo", x + 28, y + h - 20, w - 56, 16, this::capture);
        ui.button(">", x + w - 24, y + h - 20, 20, 16, () -> turn(10));
    }

    @Override
    public void renderUnscaled(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        int left = PhoneRenderer.screenX(viewX), top = PhoneRenderer.screenY(viewY);
        int width = PhoneRenderer.scaled(viewW), height = PhoneRenderer.scaled(viewH);
        int size = (int) (height * 0.7f); // pixels per block

        // The vanilla method centres the whole body in its box. Extend the box downwards so that
        // the head lands in the middle of the viewfinder, and clip to the viewfinder.
        int centerX = left + width / 2;
        int centerY = top + height / 2 + (int) (size * 0.6f);
        context.enableScissor(left, top, left + width, top + height);
        InventoryScreen.drawEntity(context, left, top, left + width, 2 * centerY - top, size, 0.0625f,
                centerX + angle, centerY, client.player);
        context.disableScissor();
    }

    private void turn(int amount) {
        angle = Math.clamp(angle + amount, -60, 60);
    }

    private void capture() {
        PhotoStore.requestCapture(PhoneRenderer.screenX(viewX), PhoneRenderer.screenY(viewY),
                PhoneRenderer.scaled(viewW), PhoneRenderer.scaled(viewH));
        NotificationSounds.beep(2.0f);
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        switch (key) {
            case Keys.LEFT -> turn(-10);
            case Keys.RIGHT -> turn(10);
            case Keys.ENTER -> capture();
            default -> { return false; }
        }
        return true;
    }
}
