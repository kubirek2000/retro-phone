package com.example.retrophone.client.app;

import com.example.retrophone.client.notification.NotificationManager;
import com.example.retrophone.client.notification.PhoneNotification;
import com.example.retrophone.client.ui.Ui;

import java.util.List;

/** Notification Center: history, mark as read, clear, and jump to the related app. */
final class NotificationsApp implements App {
    private final AppManager manager;
    private int scroll;

    NotificationsApp(AppManager manager) { this.manager = manager; }

    @Override
    public String title() { return "ALERTS"; }

    @Override
    public void onOpen() { scroll = 0; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        NotificationManager notifications = NotificationManager.get();
        ui.button("Read all", x, y + 1, w / 2 - 2, 13, notifications::markAllRead);
        ui.button("Clear", x + w / 2 + 2, y + 1, w / 2 - 2, 13, notifications::clearHistory);

        List<PhoneNotification> history = notifications.history();
        int rowY = y + 18;
        for (int i = Math.min(scroll, Math.max(0, history.size() - 1));
             i < history.size() && rowY + 20 <= y + h; i++) {
            PhoneNotification n = history.get(i);
            ui.fill(x, rowY + 1, 3, 18, n.accent());
            ui.text((n.isRead() ? "" : "* ") + n.title(), x + 6, rowY + 1);
            ui.text(Ui.trim(ui.font, n.body(), w - 8), x + 6, rowY + 11);
            ui.area(x, rowY, w, 20, () -> {
                n.markRead();
                AppManager.openFor(manager, n);
            });
            rowY += 23;
        }
        if (history.isEmpty()) ui.centered("No alerts", x, y + 60, w);
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (key != Keys.UP && key != Keys.DOWN) return false;
        onScroll(key == Keys.UP ? 1 : -1);
        return true;
    }

    @Override
    public void onScroll(double amount) {
        int last = Math.max(0, NotificationManager.get().history().size() - 1);
        scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, last);
    }
}
