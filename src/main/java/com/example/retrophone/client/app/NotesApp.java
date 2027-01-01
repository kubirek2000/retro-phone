package com.example.retrophone.client.app;

import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.ui.TextInput;
import com.example.retrophone.client.ui.Ui;

import java.util.List;

/** Local notes: create, edit (autosaved) and delete. Works offline. */
final class NotesApp implements App {
    private final TextInput input = new TextInput(400);
    private int editing = -1;
    private int scroll;

    @Override
    public String title() { return "NOTES"; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        List<String> notes = PhoneData.get().notes;
        if (editing >= 0) {
            String text = input.value() + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
            List<String> lines = ui.wrap(text, w - 4);
            int visible = (h - 22) / 9;
            int first = Math.max(0, lines.size() - visible);
            for (int i = first; i < lines.size(); i++) ui.text(lines.get(i), x + 2, y + 2 + (i - first) * 9);
            ui.button("Save", x + 4, y + h - 16, w / 2 - 8, 14, this::onBack);
            ui.button("Delete", x + w / 2 + 4, y + h - 16, w / 2 - 8, 14, () -> {
                notes.remove(editing);
                editing = -1;
                PhoneData.save();
            });
            return;
        }
        ui.button("+ New note", x, y + 1, w, 14, () -> {
            notes.addFirst("");
            edit(0);
        });
        int rowY = y + 19;
        for (int i = Math.min(scroll, Math.max(0, notes.size() - 1)); i < notes.size() && rowY + 14 <= y + h; i++) {
            int index = i;
            String first = notes.get(i).lines().findFirst().orElse("(empty)");
            ui.button(first, x, rowY, w, 14, () -> edit(index));
            rowY += 16;
        }
    }

    private void edit(int index) {
        editing = index;
        input.set(PhoneData.get().notes.get(index));
    }

    private void store() {
        if (editing >= 0) PhoneData.get().notes.set(editing, input.value());
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (editing < 0) {
            if (key != Keys.UP && key != Keys.DOWN) return false;
            onScroll(key == Keys.UP ? 1 : -1);
            return true;
        }
        if (key == Keys.ENTER) input.type('\n');
        else if (!input.key(key, modifiers)) return false;
        store();
        return true;
    }

    @Override
    public void onChar(int codepoint) {
        input.type(codepoint);
        store();
    }

    @Override
    public void onScroll(double amount) {
        int last = Math.max(0, PhoneData.get().notes.size() - 1);
        scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, last);
    }

    @Override
    public boolean isTyping() { return editing >= 0; }

    @Override
    public boolean onBack() {
        if (editing < 0) return false;
        if (input.value().isBlank()) PhoneData.get().notes.remove(editing);
        else store();
        editing = -1;
        PhoneData.save();
        return true;
    }

    @Override
    public void onClose() { onBack(); }
}
