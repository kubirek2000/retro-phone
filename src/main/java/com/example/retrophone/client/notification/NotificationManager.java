package com.example.retrophone.client.notification;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/** Banner queue and history. Used from the client thread only. */
public final class NotificationManager {
    private static final NotificationManager INSTANCE = new NotificationManager();
    private static final long BANNER_MS = 4500;
    private static final long CALL_BANNER_MS = 30_000;
    private static final int MAX_HISTORY = 30;

    private final Deque<PhoneNotification> history = new ArrayDeque<>();
    private final Deque<PhoneNotification> queue = new ArrayDeque<>();
    private PhoneNotification banner;
    private long shownAt;

    public static NotificationManager get() { return INSTANCE; }

    public void push(NotificationType type, String title, String body, UUID player) {
        PhoneNotification notification = new PhoneNotification(type, title, body, player);
        history.addFirst(notification);
        while (history.size() > MAX_HISTORY) history.removeLast();

        if (type == NotificationType.INCOMING_CALL) {
            // A call jumps the queue; the interrupted banner is shown again afterwards.
            if (banner != null) queue.addFirst(banner);
            show(notification);
        } else if (banner == null) {
            show(notification);
        } else {
            queue.addLast(notification);
        }
        NotificationSounds.play(type);
    }

    private void show(PhoneNotification notification) {
        banner = notification;
        shownAt = System.currentTimeMillis();
    }

    public void tick() {
        if (banner != null && System.currentTimeMillis() - shownAt > duration()) dismiss();
    }

    public void dismiss() {
        banner = null;
        PhoneNotification next = queue.pollFirst();
        if (next != null) show(next);
    }

    public void dismissCallBanner() {
        queue.removeIf(n -> n.type() == NotificationType.INCOMING_CALL);
        if (banner != null && banner.type() == NotificationType.INCOMING_CALL) dismiss();
    }

    public PhoneNotification banner() { return banner; }

    /** Remaining banner time, 1 down to 0. */
    public float progress() {
        return Math.max(0f, 1f - (System.currentTimeMillis() - shownAt) / (float) duration());
    }

    /** Milliseconds since the current banner was shown - used to animate its entrance/exit. */
    public long elapsedMs() { return System.currentTimeMillis() - shownAt; }

    /** How long the current banner stays up in total, in milliseconds. */
    public long durationMs() { return duration(); }

    private long duration() {
        return banner != null && banner.type() == NotificationType.INCOMING_CALL ? CALL_BANNER_MS : BANNER_MS;
    }

    public List<PhoneNotification> history() { return new ArrayList<>(history); }

    public int unreadCount() {
        return (int) history.stream().filter(n -> !n.isRead()).count();
    }

    public void markAllRead() { history.forEach(PhoneNotification::markRead); }

    public void clearHistory() { history.clear(); }

    public void reset() {
        history.clear();
        queue.clear();
        banner = null;
    }

    public void notifyNewMessage(String sender, String preview, UUID id) {
        String text = sender + ": " + preview;
        push(NotificationType.NEW_MESSAGE, "New Message", text, id);
    }

    public void notifyIncomingCall(String caller, UUID id) {
        push(NotificationType.INCOMING_CALL, "Incoming Call", caller + " is calling...", id);
    }

    public void notifyMissedCall(String caller, UUID id) {
        push(NotificationType.MISSED_CALL, "Missed Call", "Missed call from " + caller, id);
    }

    public void notifyCallEnded() {
        push(NotificationType.CALL_ENDED, "Call Ended", "The call has ended", null);
    }

    public void notifyPhotoSaved() {
        push(NotificationType.PHOTO_SAVED, "Photo Saved", "Photo added to Gallery", null);
    }

    public void notifySystem(String title, String body) {
        push(NotificationType.SYSTEM, title, body, null);
    }
}
