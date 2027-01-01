package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.ui.Ui;

final class ContactsApp implements App {
    private final AppManager manager;
    private int scroll;

    ContactsApp(AppManager manager) { this.manager = manager; }

    @Override
    public String title() { return "BOOK"; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        ContactList.render(ui, x, y + 2, w, h - 2, scroll, (contact, cx, cy, cw) -> {
            ui.button("Call", cx + cw - 58, cy, 28, 14, () -> {
                manager.open(AppManager.CALL);
                CallClient.get().call(contact);
            });
            ui.button("SMS", cx + cw - 28, cy, 28, 14, () -> manager.openConversation(contact));
        });
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (key != Keys.UP && key != Keys.DOWN) return false;
        onScroll(key == Keys.UP ? 1 : -1);
        return true;
    }

    @Override
    public void onScroll(double amount) {
        int last = CallClient.contacts().size() - 1;
        scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, Math.max(0, last));
    }
}
