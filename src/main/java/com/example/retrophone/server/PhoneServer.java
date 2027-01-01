package com.example.retrophone.server;

import com.example.retrophone.net.Payloads;
import com.example.retrophone.net.Payloads.CallResponseS2CPayload;
import com.example.retrophone.voice.VoiceBridge;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

/**
 * Server authority for messages and calls. Fabric runs play payload handlers on the server thread,
 * and so do the tick and disconnect events, so plain collections are safe here.
 */
public final class PhoneServer {
    private static final int RING_TIMEOUT_TICKS = 30 * 20;
    private static final int MESSAGE_COOLDOWN_TICKS = 10;
    private static final int CALL_COOLDOWN_TICKS = 40;

    private static final class Call {
        final UUID caller, callee;
        final int startedTick;
        boolean accepted;

        Call(UUID caller, UUID callee, int tick) {
            this.caller = caller;
            this.callee = callee;
            this.startedTick = tick;
        }

        UUID other(UUID one) { return one.equals(caller) ? callee : caller; }
    }

    /** Both participants map to the same Call object. */
    private static final Map<UUID, Call> CALLS = new HashMap<>();
    private static final Map<UUID, Integer> LAST_MESSAGE = new HashMap<>();
    private static final Map<UUID, Integer> LAST_CALL = new HashMap<>();

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(Payloads.SendMessageC2SPayload.ID, (payload, context) ->
                message(context.server(), context.player(), payload.target(), payload.message()));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.CallRequestC2SPayload.ID, (payload, context) ->
                request(context.server(), context.player(), payload.target()));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.CallAnswerC2SPayload.ID, (payload, context) ->
                answer(context.server(), context.player(), payload.accept()));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.CallEndC2SPayload.ID, (payload, context) -> {
            Call call = CALLS.get(context.player().getUuid());
            if (call != null && call.other(context.player().getUuid()).equals(payload.peer())) {
                end(context.server(), call, context.player().getUuid());
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            Call call = CALLS.get(id);
            if (call != null) end(server, call, id);
            LAST_MESSAGE.remove(id);
            LAST_CALL.remove(id);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Call call : new HashSet<>(CALLS.values())) {
                if (!call.accepted && server.getTicks() - call.startedTick > RING_TIMEOUT_TICKS) {
                    end(server, call, null);
                }
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            CALLS.clear();
            LAST_MESSAGE.clear();
            LAST_CALL.clear();
        });
    }

    private static boolean onCooldown(Map<UUID, Integer> map, UUID id, int now, int ticks) {
        Integer last = map.get(id);
        if (last != null && now - last < ticks) return true;
        map.put(id, now);
        return false;
    }

    private static void message(MinecraftServer server, ServerPlayerEntity from, UUID targetId, String text) {
        // Strip control characters and formatting codes sent by modified clients.
        String clean = text.replaceAll("[\\p{Cntrl}\u00a7]", "").trim();
        ServerPlayerEntity target = server.getPlayerManager().getPlayer(targetId);
        if (clean.isEmpty() || target == null || target == from) return;
        if (onCooldown(LAST_MESSAGE, from.getUuid(), server.getTicks(), MESSAGE_COOLDOWN_TICKS)) return;
        if (ServerPlayNetworking.canSend(target, Payloads.ReceiveMessageS2CPayload.ID)) {
            ServerPlayNetworking.send(target, new Payloads.ReceiveMessageS2CPayload(
                    from.getUuid(), from.getName().getString(), clean));
        }
    }

    private static void request(MinecraftServer server, ServerPlayerEntity caller, UUID targetId) {
        UUID callerId = caller.getUuid();
        if (CALLS.containsKey(callerId) || targetId.equals(callerId)) return;

        ServerPlayerEntity target = server.getPlayerManager().getPlayer(targetId);
        if (target == null || !ServerPlayNetworking.canSend(target, CallResponseS2CPayload.ID)) {
            send(caller, CallResponseS2CPayload.REJECTED, targetId, "Unavailable", false);
            return;
        }
        String targetName = target.getName().getString();
        if (CALLS.containsKey(targetId)
                || onCooldown(LAST_CALL, callerId, server.getTicks(), CALL_COOLDOWN_TICKS)) {
            send(caller, CallResponseS2CPayload.BUSY, targetId, targetName, false);
            return;
        }
        Call call = new Call(callerId, targetId, server.getTicks());
        CALLS.put(callerId, call);
        CALLS.put(targetId, call);
        send(caller, CallResponseS2CPayload.RINGING, targetId, targetName, false);
        send(target, CallResponseS2CPayload.RINGING, callerId, caller.getName().getString(), true);
    }

    private static void answer(MinecraftServer server, ServerPlayerEntity callee, boolean accept) {
        Call call = CALLS.get(callee.getUuid());
        // Only the person being called may answer, and only once.
        if (call == null || call.accepted || !call.callee.equals(callee.getUuid())) return;
        if (!accept) {
            end(server, call, callee.getUuid());
            return;
        }
        ServerPlayerEntity caller = server.getPlayerManager().getPlayer(call.caller);
        if (caller == null) {
            end(server, call, call.caller);
            return;
        }
        call.accepted = true;
        boolean voice = VoiceBridge.join(call.caller, call.callee);
        send(caller, CallResponseS2CPayload.ACCEPTED, call.callee, callee.getName().getString(), voice);
        send(callee, CallResponseS2CPayload.ACCEPTED, call.caller, caller.getName().getString(), voice);
    }

    /** @param endedBy who hung up, or null for a ring timeout. */
    private static void end(MinecraftServer server, Call call, UUID endedBy) {
        CALLS.remove(call.caller);
        CALLS.remove(call.callee);
        if (call.accepted) VoiceBridge.leave(call.caller, call.callee);

        boolean rejected = !call.accepted && call.callee.equals(endedBy);
        ServerPlayerEntity caller = server.getPlayerManager().getPlayer(call.caller);
        ServerPlayerEntity callee = server.getPlayerManager().getPlayer(call.callee);
        if (caller != null) {
            send(caller, rejected ? CallResponseS2CPayload.REJECTED : CallResponseS2CPayload.ENDED,
                    call.callee, "", false);
        }
        if (callee != null) {
            send(callee, CallResponseS2CPayload.ENDED, call.caller, "", false);
        }
    }

    private static void send(ServerPlayerEntity to, int state, UUID peer, String name, boolean flag) {
        if (ServerPlayNetworking.canSend(to, CallResponseS2CPayload.ID)) {
            ServerPlayNetworking.send(to, new CallResponseS2CPayload(state, peer, name, flag));
        }
    }

    private PhoneServer() {}
}
