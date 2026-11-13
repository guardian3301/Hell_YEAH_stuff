package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.compat.CuriosCompat;
import com.example.hell_yeah_stuff.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Эффект перехода в скрытность: когда игрок в накидке зажимает Shift,
 * вокруг него в объёме ±0.35 блока появляется белый дым раздатчика
 * ({@link ParticleTypes#SMOKE}).
 *
 * <p>Дым — на сервере, чтобы видели все. Переход отслеживается по смене
 * состояния «накидка + Shift».
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class StealthCloakHandler {

    /** Полуразмер объёма частиц вокруг игрока (блоков). */
    private static final double SPREAD = 0.35D;
    /** Сколько частиц за один переход. */
    private static final int PARTICLE_COUNT = 30;

    /** Кто сейчас скрыт — для отлова момента перехода. */
    private static final Set<UUID> HIDDEN = new HashSet<>();

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean hidden = player.isShiftKeyDown()
                && !CuriosCompat.findCurioInSlot(player, CuriosCompat.BACK_SLOT,
                        ModItems.STEALTH_CLOAK.get()).isEmpty();
        UUID id = player.getUUID();
        boolean was = HIDDEN.contains(id);
        if (hidden == was) return;
        if (hidden) {
            HIDDEN.add(id);
        } else {
            HIDDEN.remove(id);
        }
        // Пыль только при входе в скрытность.
        if (hidden && player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SMOKE,
                    player.getX(),
                    player.getY() + player.getBbHeight() * 0.5D,
                    player.getZ(),
                    PARTICLE_COUNT, SPREAD, SPREAD, SPREAD, 0.01D);
        }
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        HIDDEN.remove(event.getEntity().getUUID());
    }

    private StealthCloakHandler() {}
}
