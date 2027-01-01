package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.ui.TextInput;
import com.example.retrophone.client.ui.Ui;
import com.example.retrophone.client.net.Protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Inbox and chat view. */
final class MessagesApp implements App {
    private final TextInput input = new TextInput(Protocol.MAX_MESSAGE);
    private CallClient.Contact open;
    private boolean picking;
    private int scroll;

    void show(CallClient.Contact contact) {
        open = contact;
        picking = false;
        scroll = 0;
        input.set("");
        input.focused = true;
    }

    @Override
    public String title() { return "SMS"; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        if (open != null) renderChat(ui, x, y, w, h);
        else if (picking) {
            ContactList.render(ui, x, y + 2, w, h - 2, scroll,
                    (contact, cx, cy, cw) -> ui.button("Write", cx + cw - 36, cy, 36, 14, () -> show(contact)));
        } else renderInbox(ui, x, y, w, h);
    }

    private void renderInbox(Ui ui, int x, int y, int w, int h) {
        ui.button("+ New message", x, y + 1, w, 14, () -> {
            picking = true;
            scroll = 0;
        });
        List<String> ids = new ArrayList<>(PhoneData.get().conversations.keySet());
        int rowY = y + 19;
        for (int i = Math.min(scroll, Math.max(0, ids.size() - 1)); i < ids.size() && rowY + 20 <= y + h; i++) {
            String id = ids.get(i);
            PhoneData.Conversation c = PhoneData.get().conversations.get(id);
            String head = c.name + (c.unread > 0 ? " (" + c.unread + ")" : "");
            ui.text(Ui.trim(ui.font, head, w - 4), x + 2, rowY + 1);
            if (!c.messages.isEmpty()) {
                ui.text(Ui.trim(ui.font, c.messages.getLast().text, w - 10), x + 8, rowY + 11);
            }
            ui.fill(x, rowY + 20, w, 1, ui.ink());
            ui.area(x, rowY, w, 20, () -> show(new CallClient.Contact(UUID.fromString(id), c.name)));
            rowY += 23;
        }
        if (ids.isEmpty()) ui.centered("Inbox empty", x, y + 60, w);
    }

    private void renderChat(Ui ui, int x, int y, int w, int h) {
        PhoneData.Conversation c = PhoneData.get().conversations.get(open.id().toString());
        if (c != null && c.unread > 0) {
            c.unread = 0;
            PhoneData.save();
        }
        ui.centered(Ui.trim(ui.font, open.name(), w), x, y + 1, w);

        // Compose box grows upwards, up to three lines.
        String draft = input.value() + (input.focused && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        List<String> draftLines = ui.wrap(draft, w - 32);
        int lines = Math.min(3, draftLines.size());
        int boxY = y + h - lines * 9 - 5;
        ui.fill(x, boxY, w, 1, ui.ink());
        for (int i = 0; i < lines; i++) {
            ui.text(draftLines.get(draftLines.size() - lines + i), x + 2, boxY + 4 + i * 9);
        }
        ui.area(x, boxY, w - 28, y + h - boxY, () -> input.focused = true);
        ui.button("Send", x + w - 27, y + h - 13, 27, 13, this::send);

        if (c == null) return;
        // Draw bubbles bottom-up, newest last. "scroll" counts messages hidden below.
        int bottom = boxY - 3;
        for (int i = c.messages.size() - 1 - scroll; i >= 0 && bottom > y + 12; i--) {
            PhoneData.Message m = c.messages.get(i);
            List<String> text = ui.wrap(m.text, w - 24);
            int bubbleH = text.size() * 9 + 5;
            int bubbleW = 6 + text.stream().mapToInt(ui.font::getWidth).max().orElse(0);
            int bx = m.mine ? x + w - bubbleW : x;
            int by = bottom - bubbleH;
            if (by < y + 11) break;
            // Sent bubbles in the accent colour on the right, received in neutral grey on the left.
            int bubbleColor = m.mine ? Ui.BLUE : (PhoneData.get().darkTheme ? 0xFF2B3040 : 0xFFDDE1E8);
            int textColor = m.mine ? 0xFFFFFFFF : (PhoneData.get().darkTheme ? 0xFFE6ECFF : 0xFF1C2333);
            ui.roundedRect(bx, by, bubbleW, bubbleH, bubbleColor);
            for (int line = 0; line < text.size(); line++) {
                ui.context.drawText(ui.font, text.get(line), bx + 3, by + 3 + line * 9, textColor, false);
            }
            bottom = by - 2;
        }
    }

    private void send() {
        if (input.value().isBlank()) return;
        CallClient.get().sendMessage(open, input.value());
        input.set("");
        scroll = 0;
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (open != null && key == Keys.ENTER) {
            send();
            return true;
        }
        if (key == Keys.UP || key == Keys.DOWN) {
            onScroll(key == Keys.UP ? 1 : -1);
            return true;
        }
        return open != null && input.key(key, modifiers);
    }

    @Override
    public void onChar(int codepoint) { input.type(codepoint); }

    @Override
    public void onScroll(double amount) {
        int step = (int) Math.signum(amount);
        if (open == null) {
            scroll = Math.max(0, scroll - step);
        } else {
            PhoneData.Conversation c = PhoneData.get().conversations.get(open.id().toString());
            int max = c == null ? 0 : c.messages.size() - 1;
            scroll = Math.clamp(scroll + step, 0, Math.max(0, max));
        }
    }

    @Override
    public boolean isTyping() { return open != null && input.focused; }

    @Override
    public boolean onBack() {
        if (open == null && !picking) return false;
        open = null;
        picking = false;
        scroll = 0;
        return true;
    }
}
