package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.notification.PhoneNotification;
import com.example.retrophone.client.ui.Ui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Home screen plus a back stack of apps. */
public final class AppManager {
    public static final int CALL = 0, MESSAGES = 1, CAMERA = 2, GALLERY = 3, NOTIFICATIONS = 10;

    private final MessagesApp messages = new MessagesApp();
    private final List<App> apps;
    private final App home = new HomeApp();
    private final Deque<App> stack = new ArrayDeque<>();

    public AppManager() {
        // Order must match the constants above and the labels in HomeApp.
        apps = List.of(new CallApp(), messages, new CameraApp(), new GalleryApp(), new SnakeApp(),
                new FlappyApp(), new ContactsApp(this), new NotesApp(), new CalculatorApp(),
                new ClockApp(), new NotificationsApp(this), new SettingsApp());
    }

    public App current() {
        return stack.isEmpty() ? home : stack.peek();
    }

    public void open(int index) {
        App app = apps.get(index);
        if (current() == app) return;
        current().onClose();
        stack.remove(app);
        stack.push(app);
        app.onOpen();
    }

    public void openConversation(CallClient.Contact contact) {
        open(MESSAGES);
        messages.show(contact);
    }

    /** @return false if already on the home screen with nothing to go back from. */
    public boolean back() {
        if (current().onBack()) return true;
        if (stack.isEmpty()) return false;
        stack.pop().onClose();
        current().onOpen();
        return true;
    }

    public void home() {
        current().onClose();
        stack.clear();
    }

    public static void openFor(AppManager manager, PhoneNotification notification) {
        switch (notification.type()) {
            case INCOMING_CALL, MISSED_CALL, CALL_ENDED -> manager.open(CALL);
            case PHOTO_SAVED -> manager.open(GALLERY);
            case NEW_MESSAGE -> CallClient.contacts().stream()
                    .filter(c -> c.id().equals(notification.relatedPlayer()))
                    .findFirst()
                    .ifPresentOrElse(manager::openConversation, () -> manager.open(MESSAGES));
            default -> manager.open(NOTIFICATIONS);
        }
    }

    private final class HomeApp implements App {
        private static final String[] LABELS = {
                "Call", "SMS", "Cam", "Photos", "Snake", "Flappy",
                "Book", "Notes", "Calc", "Clock", "Alerts", "Setup"};
        private int selected;

        @Override
        public String title() { return "MENU"; }

        @Override
        public void render(Ui ui, int x, int y, int w, int h) {
            int cellW = w / 3, cellH = h / 4;
            for (int i = 0; i < LABELS.length; i++) {
                int index = i;
                int cx = x + (i % 3) * cellW, cy = y + (i / 3) * cellH;
                ui.button(LABELS[i], cx + 2, cy + 3, cellW - 4, cellH - 6, () -> open(index));
                if (i == selected) ui.fill(cx + 5, cy + cellH - 8, cellW - 10, 2, ui.ink());
            }
        }

        @Override
        public boolean onKey(int key, int modifiers) {
            switch (key) {
                case Keys.LEFT -> selected = Math.floorMod(selected - 1, LABELS.length);
                case Keys.RIGHT -> selected = Math.floorMod(selected + 1, LABELS.length);
                case Keys.UP -> selected = Math.floorMod(selected - 3, LABELS.length);
                case Keys.DOWN -> selected = Math.floorMod(selected + 3, LABELS.length);
                case Keys.ENTER -> open(selected);
                default -> { return false; }
            }
            return true;
        }
    }
}
