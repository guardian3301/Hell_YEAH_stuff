package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.compat.CuriosCompat;
import com.example.hell_yeah_stuff.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Скрытность накидки (сервер): при входе в скрытность вокруг игрока в
 * объёме ±0.35 блока появляется белый дым раздатчика
 * ({@link ParticleTypes#SMOKE}), и мобы перестают обращать на игрока
 * внимание — цель на игрока не выставляется вовсе, а существующая
 * сбрасывается. Исключение: дистанция до моба не больше
 * {@link #MOB_NOTICE_RANGE} блока — вплотную мобы игрока замечают.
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
    /** Дистанция, ближе которой мобы всё же замечают игрока (блоков). */
    private static final double MOB_NOTICE_RANGE = 0.75D;
    /** Как часто (в тиках) сбрасывать существующие цели на скрытого игрока. */
    private static final int TARGET_CLEAR_INTERVAL = 10;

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
        if (hidden == was) {
            // Пока скрыт: раз в TARGET_CLEAR_INTERVAL тиков сбрасываем цели
            // мобов, которые держат игрока с дистанции дальше порога.
            if (hidden && player.tickCount % TARGET_CLEAR_INTERVAL == 0) {
                clearTargets(player, true);
            }
            return;
        }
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
            // Вход в скрытность: сбросить всех, кто уже целится.
            clearTargets(player, false);
        }
    }

    /** Сбрасывает цели мобов на скрытого игрока.
     *
     * @param onlyFar true — сбрасывать только цели дальше {@link #MOB_NOTICE_RANGE}. */
    private static void clearTargets(ServerPlayer player, boolean onlyFar) {
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(64.0D),
                mob -> mob.getTarget() == player
                        && (!onlyFar || mob.distanceToSqr(player) > MOB_NOTICE_RANGE * MOB_NOTICE_RANGE))) {
            mob.setTarget(null);
        }
    }

    /** Мобы не выставляют скрытого игрока целью дальше порога дистанции. */
    @SubscribeEvent
    static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player)) return;
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (!HIDDEN.contains(player.getUUID())) return;
        if (mob.distanceToSqr(player) > MOB_NOTICE_RANGE * MOB_NOTICE_RANGE) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        HIDDEN.remove(event.getEntity().getUUID());
    }

    private StealthCloakHandler() {}
}
