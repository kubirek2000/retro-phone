package com.example.retrophone.client.call;

import com.example.retrophone.client.audio.VoiceAudio;
import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.net.Protocol;
import com.example.retrophone.client.net.RelayClient;
import com.example.retrophone.client.net.RelayService;
import com.example.retrophone.client.notification.NotificationManager;
import com.example.retrophone.client.video.Video;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Client side of calls and SMS, including the offline "Echo Bot" that plays your voice back. */
public final class CallClient {
    public enum State { IDLE, DIALING, INCOMING, ACTIVE }

    public record Contact(UUID id, String name, boolean online) {
        public Contact(UUID id, String name) { this(id, name, true); }
    }

    public static final Contact ECHO = new Contact(new UUID(0L, 1L), "Echo Bot");
    private static final int ECHO_DELAY_PACKETS = 50; // one second
    private static final int VOICE_PACKET_BYTES = 164;
    private static final CallClient INSTANCE = new CallClient();

    private final ArrayDeque<byte[]> echo = new ArrayDeque<>();
    private State state = State.IDLE;
    private Contact peer;
    private VoiceAudio audio;
    private long since;
    private int botTicks;
    private int botReplyTicks;
    private String status = "";

    public static CallClient get() { return INSTANCE; }

    public State state() { return state; }
    public Contact peer() { return peer; }
    public String status() { return status; }
    public boolean isRinging() { return state == State.INCOMING; }
    public boolean isMuted() { return audio != null && audio.isMuted(); }
    public long seconds() { return (System.currentTimeMillis() - since) / 1000; }

    private boolean speaker = true;
    private byte[] echoPicture;

    public boolean isSpeakerOn() { return speaker; }

    public void toggleSpeaker() {
        speaker = !speaker;
        if (audio != null) audio.setVolume(speaker ? PhoneData.get().voiceVolume : 0f);
    }

    public void toggleCamera() {
        if (state != State.ACTIVE) return;
        Video.setCamera(Video.camera() == Video.Camera.OFF ? Video.Camera.FRONT : Video.Camera.OFF);
    }

    public void flipCamera() {
        if (state != State.ACTIVE) return;
        Video.setCamera(Video.camera() == Video.Camera.FRONT ? Video.Camera.BACK : Video.Camera.FRONT);
    }

    public void receiveVideo(byte[] jpeg) {
        if (state == State.ACTIVE && !ECHO.equals(peer)) Video.REMOTE.show(jpeg);
    }

    public void toggleMute() {
        if (audio != null) audio.toggleMute();
    }

    /** Test contact first, then friends: online ones before offline ones. */
    public static List<Contact> contacts() {
        List<UUID> online = RelayService.peers().stream().map(RelayClient.Peer::id).toList();
        List<Contact> list = new ArrayList<>();
        PhoneData.get().friends.forEach((key, name) -> {
            UUID id = UUID.fromString(key);
            list.add(new Contact(id, name, online.contains(id)));
        });
        list.sort((a, b) -> Boolean.compare(b.online(), a.online()));
        list.addFirst(ECHO);
        return list;
    }

    public void call(Contact target) {
        if (state != State.IDLE) return;
        peer = target;
        if (target.equals(ECHO)) {
            state = State.DIALING;
            botTicks = 40;
            status = "Ringing...";
        } else if (RelayService.isOnline()) {
            state = State.DIALING;
            status = "Ringing...";
            RelayService.client().call(target.id());
        } else {
            status = RelayService.status();
        }
    }

    public void answer(boolean accept) {
        if (state == State.INCOMING && RelayService.isOnline()) RelayService.client().answer(accept);
    }

    public void hangUp() {
        if (state == State.IDLE) return;
        if (!ECHO.equals(peer) && RelayService.isOnline()) RelayService.client().hangUp(peer.id());
        finish("Call ended");
    }

    public void handle(int event, UUID id, String name, boolean incoming) {
        if (event == Protocol.RINGING && incoming) {
            // Busy with the local Echo Bot: the relay does not know, so decline here.
            if (state != State.IDLE && ECHO.equals(peer)) finish("Call ended");
            peer = new Contact(id, name);
            state = State.INCOMING;
            status = "Incoming call";
            NotificationManager.get().notifyIncomingCall(name, id);
            return;
        }
        if (peer == null || !peer.id().equals(id)) return;
        switch (event) {
            case Protocol.ACCEPTED -> {
                activate("Connected");
                NotificationManager.get().dismissCallBanner();
            }
            case Protocol.REJECTED -> finish("Call rejected");
            case Protocol.BUSY -> finish("Line busy");
            case Protocol.ENDED -> {
                if (state == State.INCOMING) {
                    NotificationManager.get().notifyMissedCall(peer.name(), peer.id());
                } else if (state == State.ACTIVE) {
                    NotificationManager.get().notifyCallEnded();
                }
                finish("Call ended");
            }
            default -> { }
        }
    }

    private void activate(String message) {
        state = State.ACTIVE;
        since = System.currentTimeMillis();
        status = message;
        UUID target = peer.id();
        boolean test = ECHO.equals(peer);
        MinecraftClient game = MinecraftClient.getInstance();
        audio = new VoiceAudio(packet -> {
            if (test) {
                game.execute(() -> echo(target, packet));
            } else if (RelayService.isOnline()) {
                RelayService.client().voice(packet);
            }
        }, problem -> game.execute(() -> NotificationManager.get().notifySystem("Voice", problem)));
        audio.setVolume(PhoneData.get().voiceVolume);
        speaker = true;
        // The camera starts switched off; nothing is filmed until you press the camera button.
        Video.start(jpeg -> {
            if (test) echoPicture = jpeg;
            else if (RelayService.isOnline()) RelayService.client().video(jpeg);
        });
    }

    private void echo(UUID target, byte[] packet) {
        if (audio == null || !peer.id().equals(target)) return;
        echo.addLast(packet);
        if (echo.size() > ECHO_DELAY_PACKETS) audio.play(echo.removeFirst());
    }

    public void receiveVoice(byte[] packet) {
        if (state == State.ACTIVE && audio != null && !ECHO.equals(peer)
                && packet.length == VOICE_PACKET_BYTES) {
            audio.play(packet);
        }
    }

    private void finish(String message) {
        state = State.IDLE;
        status = message;
        botTicks = 0;
        if (audio != null) audio.stop();
        audio = null;
        echo.clear();
        echoPicture = null;
        Video.stop();
        NotificationManager.get().dismissCallBanner();
    }

    public void connectionLost() {
        if (state != State.IDLE && !ECHO.equals(peer)) finish("Connection lost");
    }

    public void sendMessage(Contact to, String text) {
        String clean = text.trim();
        if (clean.isEmpty()) return;
        if (to.equals(ECHO)) {
            botReplyTicks = 30;
        } else if (RelayService.isOnline()
                && contacts().stream().anyMatch(c -> c.id().equals(to.id()) && c.online())) {
            RelayService.client().sendMessage(to.id(), clean);
        } else {
            NotificationManager.get().notifySystem("Not delivered", to.name() + " is unreachable");
            return;
        }
        PhoneData.addMessage(to.id(), to.name(), clean, true);
    }

    public void receiveMessage(UUID sender, String name, String text) {
        PhoneData.addMessage(sender, name, text, false);
        NotificationManager.get().notifyNewMessage(name, text, sender);
    }

    public void tick() {
        // Echo Bot "films" whatever you send, so you can test video with one account.
        if (echoPicture != null && state == State.ACTIVE) {
            Video.REMOTE.show(echoPicture);
            echoPicture = null;
        }
        if (botTicks > 0 && --botTicks == 0 && state == State.DIALING && ECHO.equals(peer)) {
            activate("Echo test: speak");
        }
        if (botReplyTicks > 0 && --botReplyTicks == 0) {
            receiveMessage(ECHO.id(), ECHO.name(), "Beep! Your message arrived.");
        }
    }
}
