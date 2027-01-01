package com.example.retrophone.client.friends;

import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.net.Protocol;
import com.example.retrophone.client.net.RelayService;
import com.example.retrophone.client.notification.NotificationManager;
import com.example.retrophone.client.notification.NotificationType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Friend list (saved on this computer) and pending invites. Client thread only. */
public final class Friends {
    private static final Map<UUID, String> REQUESTS = new LinkedHashMap<>();

    public static Map<UUID, String> requests() { return REQUESTS; }

    public static void sync() {
        if (!RelayService.isOnline()) return;
        List<UUID> ids = PhoneData.get().friends.keySet().stream().map(UUID::fromString).toList();
        RelayService.client().friends(ids);
    }

    public static void invite(String name) {
        String clean = name.trim();
        if (clean.isEmpty()) return;
        if (!RelayService.isOnline()) {
            NotificationManager.get().notifySystem("Friends", RelayService.status());
        } else if (PhoneData.get().friends.size() >= Protocol.MAX_FRIENDS) {
            NotificationManager.get().notifySystem("Friends", "Friend list is full");
        } else {
            RelayService.client().invite(clean);
        }
    }

    public static void request(UUID from, String name) {
        if (PhoneData.get().friends.containsKey(from.toString())) {
            // They lost us from their list: accept again without asking.
            RelayService.client().answerInvite(from, true);
            return;
        }
        REQUESTS.put(from, name);
        NotificationManager.get().push(NotificationType.FRIEND_REQUEST, "Friend invite",
                name + " wants to be friends", from);
    }

    public static void answer(UUID from, boolean accept) {
        if (!RelayService.isOnline()) return;
        REQUESTS.remove(from);
        RelayService.client().answerInvite(from, accept);
    }

    public static void add(UUID id, String name) {
        REQUESTS.remove(id);
        PhoneData.get().friends.put(id.toString(), name);
        PhoneData.save();
        sync();
        NotificationManager.get().notifySystem("Friends", name + " is now your friend");
    }

    public static void remove(UUID id) {
        PhoneData.get().friends.remove(id.toString());
        PhoneData.save();
        sync();
    }

    private Friends() {}
}
