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
                    (contact, cx, cy, cw) -> {
                        if (contact.online()) {
                            ui.button("Call", cx + cw - 30, cy, 30, 14, Ui.GREEN, () -> call.call(contact));
                        }
                    });
            return;
        }
        ui.avatar(call.peer().name(), true, x + (w - 32) / 2, y + 6, 32);
        ui.centered(Ui.trim(ui.font, call.peer().name(), w), x, y + 42, w);
        ui.centered(Ui.trim(ui.font, call.status(), w), x, y + 56, w);
        if (call.state() == CallClient.State.ACTIVE) {
            long s = call.seconds();
            ui.centered(String.format("%02d:%02d", s / 60, s % 60), x, y + 70, w);
        }
        if (call.state() == CallClient.State.INCOMING) {
            ui.button("Accept", x + 4, y + h - 24, w / 2 - 8, 18, Ui.GREEN, () -> call.answer(true));
            ui.button("Reject", x + w / 2 + 4, y + h - 24, w / 2 - 8, 18, Ui.RED, () -> call.answer(false));
        } else {
            if (call.state() == CallClient.State.ACTIVE) {
                ui.button(call.isMuted() ? "Unmute mic" : "Mute mic", x + 20, y + h - 46, w - 40, 18,
                        call::toggleMute);
            }
            ui.button("Hang up", x + 20, y + h - 24, w - 40, 18, Ui.RED, call::hangUp);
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
