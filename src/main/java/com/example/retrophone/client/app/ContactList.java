package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.ui.Ui;

import java.util.List;

/** Scrollable list of contacts, shared by Call, Messages and Contacts. */
final class ContactList {
    interface Row {
        void draw(CallClient.Contact contact, int x, int y, int w);
    }

    static void render(Ui ui, int x, int y, int w, int h, int scroll, Row actions) {
        List<CallClient.Contact> contacts = CallClient.contacts();
        int rowY = y;
        for (int i = Math.min(scroll, contacts.size() - 1); i < contacts.size() && rowY + 14 <= y + h; i++) {
            CallClient.Contact contact = contacts.get(i);
            ui.text(Ui.trim(ui.font, contact.name(), w - 64), x + 1, rowY + 3);
            actions.draw(contact, x, rowY, w);
            rowY += 17;
        }
    }

    private ContactList() {}
}
