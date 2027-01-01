package com.example.retrophone.client.net;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.friends.Friends;
import com.example.retrophone.client.notification.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

import java.util.List;
import java.util.UUID;

/**
 * Glue between the relay connection and the game. The connection starts when you enter a world
 * and survives server switching; it closes after 30 seconds in the menus.
 */
public final class RelayService {
    private static final int MENU_TICKS = 30 * 20;

    private static RelayClient client;
    private static List<RelayClient.Peer> peers = List.of();
    private static String status = "Relay not set";
    private static int menuTicks;

    public static RelayClient client() { return client; }
    public static boolean isOnline() { return client != null && client.isReady(); }
    public static List<RelayClient.Peer> peers() { return peers; }
    public static String status() { return status; }

    public static void tick(MinecraftClient game) {
        if (game.world != null) {
            menuTicks = 0;
            if (client == null) connect(game);
        } else if (client != null && ++menuTicks > MENU_TICKS) {
            disconnect();
        }
    }

    /** Call after the settings change; the next tick reconnects. */
    public static void disconnect() {
        if (client == null) return;
        client.stop();
        client = null;
        peers = List.of();
        status = "Offline";
        CallClient.get().connectionLost();
    }

    private static void connect(MinecraftClient game) {
        PhoneData.Data data = PhoneData.get();
        if (data.relayUrl == null || data.relayUrl.isBlank()) {
            status = "Relay not set";
            return;
        }
        Session session = game.getSession();
        RelayClient.Config config = new RelayClient.Config(data.relayUrl,
                data.relayPassword, session.getUsername());
        // The access token goes only to Mojang, never to the relay.
        RelayClient.Authenticator authenticator = hash -> game.getApiServices().sessionService()
                .joinServer(session.getUuidOrNull(), session.getAccessToken(), hash);
        Events events = new Events(game);
        client = new RelayClient(config, authenticator, events);
        events.owner = client;
        client.start();
    }

    /** Moves callbacks to the client thread and ignores those of a replaced connection. */
    private static final class Events implements RelayClient.Listener {
        private final MinecraftClient game;
        private RelayClient owner;

        Events(MinecraftClient game) { this.game = game; }

        private void run(Runnable task) {
            game.execute(() -> {
                if (owner == client) task.run();
            });
        }

        @Override
        public void status(String value) { run(() -> status = value); }

        @Override
        public void presence(List<RelayClient.Peer> list) { run(() -> peers = List.copyOf(list)); }

        @Override
        public void message(UUID sender, String name, String text) {
            run(() -> CallClient.get().receiveMessage(sender, name, text));
        }

        @Override
        public void call(int state, UUID peer, String name, boolean incoming) {
            run(() -> CallClient.get().handle(state, peer, name, incoming));
        }

        @Override
        public void voice(byte[] audio) { run(() -> CallClient.get().receiveVoice(audio)); }

        @Override
        public void video(byte[] jpeg) { run(() -> CallClient.get().receiveVideo(jpeg)); }

        @Override
        public void notice(String text) { run(() -> NotificationManager.get().notifySystem("Relay", text)); }

        @Override
        public void friendRequest(UUID from, String name) { run(() -> Friends.request(from, name)); }

        @Override
        public void friendAdded(UUID id, String name) { run(() -> Friends.add(id, name)); }

        @Override
        public void online() { run(Friends::sync); }

        @Override
        public void disconnected() {
            run(() -> {
                peers = List.of();
                CallClient.get().connectionLost();
            });
        }
    }

    private RelayService() {}
}
