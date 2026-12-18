package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.entity.AcquelebristicHookEntity;
import com.example.hell_yeah_stuff.item.AcquelebristicHookItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class HookSlideHandler {
    private static final Set<ServerPlayer> SNEAKING = Collections.newSetFromMap(new WeakHashMap<>());

    private HookSlideHandler() {}

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.isShiftKeyDown()) {
            SNEAKING.remove(player);
            return;
        }
        // Consume the press even if the player has no wall or hook. Holding sneak cannot reattach.
        if (!SNEAKING.add(player) || !AcquelebristicHookEntity.canSlide(player)) return;
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof AcquelebristicHookItem) {
                AcquelebristicHookEntity.trySlide(player, hand);
                return;
            }
        }
    }
}