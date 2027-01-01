package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.notification.PhoneNotification;
import com.example.retrophone.client.ui.Ui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Home screen plus a back stack of apps. */
public final class AppManager {
    public static final int CALL = 0, MESSAGES = 1, CAMERA = 2, GALLERY = 3, FRIENDS = 6, NOTIFICATIONS = 10;

    private final MessagesApp messages = new MessagesApp();
    private final List<App> apps;
    private final App home = new HomeApp();
    private final Deque<App> stack = new ArrayDeque<>();

    public AppManager() {
        // Order must match the constants above and the labels in HomeApp.
        apps = List.of(new CallApp(this), messages, new CameraApp(), new GalleryApp(), new SnakeApp(),
                new FlappyApp(), new FriendsApp(this), new NotesApp(), new CalculatorApp(),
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
            case FRIEND_REQUEST -> manager.open(FRIENDS);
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
        private int selected;

        @Override
        public String title() { return "MENU"; }

        @Override
        public void render(Ui ui, int x, int y, int w, int h) {
            HomeScreen.render(ui, x, y, w, h, selected, AppManager.this::open);
        }

        @Override
        public boolean onKey(int key, int modifiers) {
            switch (key) {
                case Keys.LEFT -> selected = Math.floorMod(selected - 1, HomeScreen.LABELS.length);
                case Keys.RIGHT -> selected = Math.floorMod(selected + 1, HomeScreen.LABELS.length);
                case Keys.UP -> selected = Math.floorMod(selected - 3, HomeScreen.LABELS.length);
                case Keys.DOWN -> selected = Math.floorMod(selected + 3, HomeScreen.LABELS.length);
                case Keys.ENTER -> open(selected);
                default -> { return false; }
            }
            return true;
        }
    }
}
