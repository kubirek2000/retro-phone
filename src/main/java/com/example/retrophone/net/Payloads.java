package com.example.retrophone.net;

import com.example.retrophone.RetroPhone;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Uuids;

import java.util.UUID;

/** Every packet of the mod. String codecs are length limited, so oversized data is rejected on decode. */
public final class Payloads {
    public static final int MAX_MESSAGE = 160;

    private static <T extends CustomPayload> CustomPayload.Id<T> id(String path) {
        return new CustomPayload.Id<>(RetroPhone.id(path));
    }

    public record SendMessageC2SPayload(UUID target, String message) implements CustomPayload {
        public static final Id<SendMessageC2SPayload> ID = Payloads.id("send_message");
        public static final PacketCodec<RegistryByteBuf, SendMessageC2SPayload> CODEC = PacketCodec.tuple(
                Uuids.PACKET_CODEC, SendMessageC2SPayload::target,
                PacketCodecs.string(MAX_MESSAGE), SendMessageC2SPayload::message,
                SendMessageC2SPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CallRequestC2SPayload(UUID target) implements CustomPayload {
        public static final Id<CallRequestC2SPayload> ID = Payloads.id("call_request");
        public static final PacketCodec<RegistryByteBuf, CallRequestC2SPayload> CODEC = PacketCodec.tuple(
                Uuids.PACKET_CODEC, CallRequestC2SPayload::target,
                CallRequestC2SPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Accept or reject an incoming call. */
    public record CallAnswerC2SPayload(boolean accept) implements CustomPayload {
        public static final Id<CallAnswerC2SPayload> ID = Payloads.id("call_answer");
        public static final PacketCodec<RegistryByteBuf, CallAnswerC2SPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.BOOLEAN, CallAnswerC2SPayload::accept,
                CallAnswerC2SPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Hang up, or cancel an outgoing call. {@code peer} guards against stale packets. */
    public record CallEndC2SPayload(UUID peer) implements CustomPayload {
        public static final Id<CallEndC2SPayload> ID = Payloads.id("call_end");
        public static final PacketCodec<RegistryByteBuf, CallEndC2SPayload> CODEC = PacketCodec.tuple(
                Uuids.PACKET_CODEC, CallEndC2SPayload::peer,
                CallEndC2SPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record ReceiveMessageS2CPayload(UUID sender, String senderName, String message) implements CustomPayload {
        public static final Id<ReceiveMessageS2CPayload> ID = Payloads.id("receive_message");
        public static final PacketCodec<RegistryByteBuf, ReceiveMessageS2CPayload> CODEC = PacketCodec.tuple(
                Uuids.PACKET_CODEC, ReceiveMessageS2CPayload::sender,
                PacketCodecs.string(64), ReceiveMessageS2CPayload::senderName,
                PacketCodecs.string(MAX_MESSAGE), ReceiveMessageS2CPayload::message,
                ReceiveMessageS2CPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** {@code flag}: for RINGING "this is an incoming call", for ACCEPTED "voice group was created". */
    public record CallResponseS2CPayload(int state, UUID peer, String peerName, boolean flag) implements CustomPayload {
        public static final int RINGING = 0, ACCEPTED = 1, REJECTED = 2, ENDED = 3, BUSY = 4;

        public static final Id<CallResponseS2CPayload> ID = Payloads.id("call_response");
        public static final PacketCodec<RegistryByteBuf, CallResponseS2CPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, CallResponseS2CPayload::state,
                Uuids.PACKET_CODEC, CallResponseS2CPayload::peer,
                PacketCodecs.string(64), CallResponseS2CPayload::peerName,
                PacketCodecs.BOOLEAN, CallResponseS2CPayload::flag,
                CallResponseS2CPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(SendMessageC2SPayload.ID, SendMessageC2SPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CallRequestC2SPayload.ID, CallRequestC2SPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CallAnswerC2SPayload.ID, CallAnswerC2SPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CallEndC2SPayload.ID, CallEndC2SPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ReceiveMessageS2CPayload.ID, ReceiveMessageS2CPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(CallResponseS2CPayload.ID, CallResponseS2CPayload.CODEC);
    }

    private Payloads() {}
}
