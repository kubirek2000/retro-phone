package com.example.retrophone.client.notification;

import java.util.UUID;

public final class PhoneNotification {
    private final NotificationType type;
    private final String title;
    private final String body;
    private final UUID relatedPlayer;
    private boolean read;

    PhoneNotification(NotificationType type, String title, String body, UUID relatedPlayer) {
        this.type = type;
        this.title = title;
        this.body = body;
        this.relatedPlayer = relatedPlayer;
    }

    public NotificationType type() { return type; }
    public String title() { return title; }
    public String body() { return body; }
    /** Null when the notification is not about a player. */
    public UUID relatedPlayer() { return relatedPlayer; }
    public boolean isRead() { return read; }
    public void markRead() { read = true; }

    public int accent() {
        return switch (type) {
            case INCOMING_CALL -> 0xFF22CC44;
            case FRIEND_REQUEST -> 0xFFFFAA22;
            case NEW_MESSAGE -> 0xFF4488FF;
            case MISSED_CALL -> 0xFFFF4444;
            default -> 0xFF888888;
        };
    }
}
