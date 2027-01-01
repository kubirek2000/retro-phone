package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.ui.Ui;

import java.util.List;

final class CallApp implements App {
    private int scroll;

    @Override
    public String title() { return "CALL"; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        CallClient call = CallClient.get();
        if (call.state() == CallClient.State.IDLE) {
            ui.centered(call.status(), x, y + 2, w);
            ContactList.render(ui, x, y + 14, w, h - 14, scroll,
                    (contact, cx, cy, cw) -> ui.button("Call", cx + cw - 30, cy, 30, 14, () -> call.call(contact)));
            return;
        }
        ui.centered(Ui.trim(ui.font, call.peer().name(), w), x, y + 30, w);
        ui.centered(call.status(), x, y + 46, w);
        if (call.state() == CallClient.State.ACTIVE) {
            long s = call.seconds();
            ui.centered(String.format("%02d:%02d", s / 60, s % 60), x, y + 62, w);
        }
        if (call.state() == CallClient.State.INCOMING) {
            ui.button("Accept", x + 4, y + h - 24, w / 2 - 8, 18, () -> call.answer(true));
            ui.button("Reject", x + w / 2 + 4, y + h - 24, w / 2 - 8, 18, () -> call.answer(false));
        } else {
            ui.button("Hang up", x + 20, y + h - 24, w - 40, 18, call::hangUp);
        }
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (key == Keys.UP || key == Keys.DOWN) {
            onScroll(key == Keys.UP ? 1 : -1);
            return true;
        }
        if (key == Keys.ENTER && CallClient.get().isRinging()) {
            CallClient.get().answer(true);
            return true;
        }
        return false;
    }

    @Override
    public void onScroll(double amount) {
        List<?> contacts = CallClient.contacts();
        scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, Math.max(0, contacts.size() - 1));
    }
}
