package com.example.retrophone.client.call;

import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.notification.NotificationManager;
import com.example.retrophone.net.Payloads;
import com.example.retrophone.net.Payloads.CallResponseS2CPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Client side of calls and SMS, including the offline "Echo Bot" test contact. */
public final class CallClient {
    public enum State { IDLE, DIALING, INCOMING, ACTIVE }

    public record Contact(UUID id, String name) {}

    public static final Contact ECHO = new Contact(new UUID(0L, 1L), "Echo Bot");
    private static final CallClient INSTANCE = new CallClient();

    private State state = State.IDLE;
    private Contact peer;
    private boolean voice;
    private long since;
    private int botTicks;
    private int botReplyTicks;
    private String status = "";

    public static CallClient get() { return INSTANCE; }

    public State state() { return state; }
    public Contact peer() { return peer; }
    public boolean hasVoice() { return voice; }
    public String status() { return status; }
    public boolean isRinging() { return state == State.INCOMING; }
    public long seconds() { return (System.currentTimeMillis() - since) / 1000; }

    /** Test contact first, then everyone on the tab list except yourself. */
    public static List<Contact> contacts() {
        List<Contact> list = new ArrayList<>();
        list.add(ECHO);
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getNetworkHandler() != null && client.player != null) {
            for (PlayerListEntry entry : client.getNetworkHandler().getPlayerList()) {
                UUID id = entry.getProfile().id();
                if (!id.equals(client.player.getUuid())) list.add(new Contact(id, entry.getProfile().name()));
            }
        }
        return list;
    }

    public void call(Contact target) {
        if (state != State.IDLE) return;
        peer = target;
        voice = false;
        if (target.equals(ECHO)) {
            state = State.DIALING;
            botTicks = 40;
            status = "Ringing...";
        } else if (ClientPlayNetworking.canSend(Payloads.CallRequestC2SPayload.ID)) {
            state = State.DIALING;
            status = "Ringing...";
            ClientPlayNetworking.send(new Payloads.CallRequestC2SPayload(target.id()));
        } else {
            status = "Server has no Retro Phone";
        }
    }

    public void answer(boolean accept) {
        if (state != State.INCOMING) return;
        if (ClientPlayNetworking.canSend(Payloads.CallAnswerC2SPayload.ID)) {
            ClientPlayNetworking.send(new Payloads.CallAnswerC2SPayload(accept));
        }
    }

    public void hangUp() {
        if (state == State.IDLE) return;
        if (!ECHO.equals(peer) && ClientPlayNetworking.canSend(Payloads.CallEndC2SPayload.ID)) {
            ClientPlayNetworking.send(new Payloads.CallEndC2SPayload(peer.id()));
        }
        finish("Call ended");
    }

    public void handle(CallResponseS2CPayload payload) {
        boolean samePeer = peer != null && peer.id().equals(payload.peer());
        switch (payload.state()) {
            case CallResponseS2CPayload.RINGING -> {
                if (payload.flag()) {
                    peer = new Contact(payload.peer(), payload.peerName());
                    state = State.INCOMING;
                    status = "Incoming call";
                    NotificationManager.get().notifyIncomingCall(peer.name(), peer.id());
                }
            }
            case CallResponseS2CPayload.ACCEPTED -> {
                if (!samePeer) return;
                state = State.ACTIVE;
                voice = payload.flag();
                since = System.currentTimeMillis();
                status = voice ? "Connected" : "Connected (no voice)";
                NotificationManager.get().dismissCallBanner();
            }
            case CallResponseS2CPayload.REJECTED -> {
                if (samePeer) finish("Call rejected");
            }
            case CallResponseS2CPayload.BUSY -> {
                if (samePeer) finish("Line busy");
            }
            case CallResponseS2CPayload.ENDED -> {
                if (!samePeer) return;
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

    private void finish(String message) {
        state = State.IDLE;
        status = message;
        voice = false;
        NotificationManager.get().dismissCallBanner();
    }

    public void sendMessage(Contact to, String text) {
        String clean = text.trim();
        if (clean.isEmpty()) return;
        if (to.equals(ECHO)) {
            botReplyTicks = 30;
        } else if (ClientPlayNetworking.canSend(Payloads.SendMessageC2SPayload.ID)
                && contacts().stream().anyMatch(c -> c.id().equals(to.id()))) {
            ClientPlayNetworking.send(new Payloads.SendMessageC2SPayload(to.id(), clean));
        } else {
            status = "Not delivered: player offline";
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
        if (botTicks > 0 && --botTicks == 0 && state == State.DIALING && ECHO.equals(peer)) {
            state = State.ACTIVE;
            since = System.currentTimeMillis();
            status = "Connected (test call)";
        }
        if (botReplyTicks > 0 && --botReplyTicks == 0) {
            receiveMessage(ECHO.id(), ECHO.name(), "Beep! Your message arrived.");
        }
    }

    public void reset() {
        state = State.IDLE;
        peer = null;
        status = "";
        botTicks = 0;
        botReplyTicks = 0;
    }
}
