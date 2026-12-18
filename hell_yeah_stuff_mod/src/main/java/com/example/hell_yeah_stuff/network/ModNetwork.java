package com.example.hell_yeah_stuff.network;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.client.ClientHolsterData;
import com.example.hell_yeah_stuff.event.DashTrailHandler;
import com.example.hell_yeah_stuff.event.HolsterHandler;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Регистрация сетевых пакетов оставшегося контента мода. */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class ModNetwork {

    @SubscribeEvent
    static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
        // v4: сервер начинает скольжение при нажатии Shift у стены.
        PayloadRegistrar registrar = event.registrar("4");
        registrar.playToServer(HookSlideStopPayload.TYPE, HookSlideStopPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    var entity = context.player().level().getEntity(payload.entityId());
                    if (entity instanceof com.example.hell_yeah_stuff.entity.AcquelebristicHookEntity hook
                            && hook.isSliding() && hook.owner() == context.player()) hook.discard();
                }));
        registrar.playToServer(DashPayload.TYPE, DashPayload.STREAM_CODEC, ModNetwork::handleDash);
        registrar.playToServer(HolsterPayload.TYPE, HolsterPayload.STREAM_CODEC, ModNetwork::handleHolster);
        registrar.playToServer(PhantomStrikePayload.TYPE, PhantomStrikePayload.STREAM_CODEC, ModNetwork::handlePhantomStrike);
        registrar.playToClient(HolsterSyncPayload.TYPE, HolsterSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        ClientHolsterData.update(payload.playerId(), payload.worn(), payload.holstered())));
        registrar.playToClient(PhantomStrikeSyncPayload.TYPE, PhantomStrikeSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.example.hell_yeah_stuff.client.PhantomStrikeClient.setCooldown(payload.remainingTicks())));
    }

    private static void handleDash(DashPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                DashTrailHandler.tryServerDash(player);
            }
        });
    }

    private static void handleHolster(HolsterPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                HolsterHandler.tryServerHolster(player);
            }
        });
    }

    private static void handlePhantomStrike(PhantomStrikePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                com.example.hell_yeah_stuff.event.PhantomStrikeHandler.tryServerPhantomStrike(player, payload.targetId());
            }
        });
    }

    private ModNetwork() {}
}
