package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.friends.Friends;
import com.example.retrophone.client.ui.TextInput;
import com.example.retrophone.client.ui.Ui;

import java.util.Map;
import java.util.UUID;

/** Invites, friend list with online status, and removal. */
final class FriendsApp implements App {
    private final AppManager manager;
    private final TextInput name = new TextInput(16);
    private boolean inviting;
    private CallClient.Contact selected;
    private int scroll;

    FriendsApp(AppManager manager) { this.manager = manager; }

    @Override
    public String title() { return "FRIENDS"; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        if (inviting) {
            ui.centered("Player nickname:", x, y + 20, w);
            ui.fill(x + 4, y + 34, w - 8, 16, ui.highlight());
            ui.text(name.value() + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), x + 8, y + 38);
            ui.button("Send invite", x + 10, y + 60, w - 20, 16, Ui.GREEN, this::send);
            ui.button("Cancel", x + 10, y + 82, w - 20, 16, this::onBack);
            return;
        }
        if (selected != null) {
            ui.avatar(selected.name(), selected.online(), x + (w - 36) / 2, y + 10, 36);
            ui.centered(selected.name(), x, y + 52, w);
            ui.centered(selected.online() ? "online" : "offline", x, y + 64, w);
            ui.button("Call", x + 10, y + 80, w - 20, 16, Ui.GREEN, () -> {
                manager.open(AppManager.CALL);
                CallClient.get().call(selected);
            });
            ui.button("SMS", x + 10, y + 100, w - 20, 16, () -> manager.openConversation(selected));
            ui.button("Remove friend", x + 10, y + 124, w - 20, 16, Ui.RED, () -> {
                Friends.remove(selected.id());
                selected = null;
            });
            return;
        }
        ui.button("+ Invite friend", x, y + 1, w, 15, Ui.GREEN, () -> {
            inviting = true;
            name.set("");
        });
        int top = y + 19;
        for (Map.Entry<UUID, String> request : Friends.requests().entrySet()) {
            if (top + 16 > y + h) break;
            UUID from = request.getKey();
            ui.fill(x, top - 1, w, 16, ui.highlight());
            ui.text(Ui.trim(ui.font, request.getValue(), w - 40), x + 3, top + 3);
            ui.button("OK", x + w - 34, top, 18, 14, Ui.GREEN, () -> Friends.answer(from, true));
            ui.button("X", x + w - 15, top, 14, 14, Ui.RED, () -> Friends.answer(from, false));
            top += 18;
        }
        ContactList.render(ui, x, top, w, y + h - top, scroll, (contact, cx, cy, cw) -> {
            if (!contact.equals(CallClient.ECHO)) {
                ui.button("...", cx + cw - 20, cy, 20, 14, () -> selected = contact);
            }
        });
    }

    private void send() {
        Friends.invite(name.value());
        inviting = false;
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (inviting) {
            if (key == Keys.ENTER) {
                send();
                return true;
            }
            return name.key(key, modifiers);
        }
        if (key != Keys.UP && key != Keys.DOWN) return false;
        onScroll(key == Keys.UP ? 1 : -1);
        return true;
    }

    @Override
    public void onChar(int codepoint) { name.type(codepoint); }

    @Override
    public boolean isTyping() { return inviting; }

    @Override
    public void onScroll(double amount) {
        scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, CallClient.contacts().size() - 1);
    }

    @Override
    public boolean onBack() {
        if (!inviting && selected == null) return false;
        inviting = false;
        selected = null;
        return true;
    }

    @Override
    public void onClose() {
        inviting = false;
        selected = null;
    }
}
