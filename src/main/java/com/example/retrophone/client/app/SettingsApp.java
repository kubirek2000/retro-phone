package com.example.retrophone.client.app;

import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.data.PhotoStore;
import com.example.retrophone.client.net.RelayService;
import com.example.retrophone.client.notification.NotificationSounds;
import com.example.retrophone.client.ui.Ui;

final class SettingsApp implements App {
    private boolean confirmGallery;

    @Override
    public String title() { return "SETUP"; }

    @Override
    public void onOpen() { confirmGallery = false; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        PhoneData.Data data = PhoneData.get();
        ui.button("Theme: " + (data.darkTheme ? "Dark" : "Classic"), x, y + 6, w, 16, () -> {
            data.darkTheme = !data.darkTheme;
            PhoneData.save();
        });
        ui.centered("Volume " + Math.round(data.volume * 100) + "%", x, y + 34, w);
        ui.button("-", x, y + 30, 20, 16, () -> volume(-0.1f));
        ui.button("+", x + w - 20, y + 30, 20, 16, () -> volume(0.1f));
        ui.button(confirmGallery ? "Really delete all?" : "Clear gallery", x, y + 56, w, 16, () -> {
            if (confirmGallery) PhotoStore.deleteAll();
            confirmGallery = !confirmGallery;
        });
        ui.button("Clear messages", x, y + 78, w, 16, () -> {
            data.conversations.clear();
            PhoneData.save();
        });
        ui.button("Reset high scores", x, y + 100, w, 16, () -> {
            data.snakeHigh = 0;
            data.flappyHigh = 0;
            PhoneData.save();
        });
        ui.centered(Ui.trim(ui.font, RelayService.status(), w), x, y + 124, w);
    }

    private void volume(float step) {
        PhoneData.get().volume = Math.clamp(Math.round((PhoneData.get().volume + step) * 10) / 10f, 0f, 1f);
        PhoneData.save();
        NotificationSounds.beep(1.2f);
    }
}
