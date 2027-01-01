package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.ui.Ui;

import java.util.List;

/** Scrollable list of contacts, shared by Call, Messages and Friends. */
final class ContactList {
    interface Row {
        void draw(CallClient.Contact contact, int x, int y, int w);
    }

    static void render(Ui ui, int x, int y, int w, int h, int scroll, Row actions) {
        List<CallClient.Contact> contacts = CallClient.contacts();
        int rowY = y;
        for (int i = Math.clamp(scroll, 0, contacts.size() - 1); i < contacts.size() && rowY + 16 <= y + h; i++) {
            CallClient.Contact contact = contacts.get(i);
            ui.avatar(contact.name(), contact.online(), x, rowY, 14);
            ui.text(Ui.trim(ui.font, contact.name(), w - 56), x + 17, rowY + 3);
            actions.draw(contact, x, rowY, w);
            rowY += 18;
        }
    }

    private ContactList() {}
}
