package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.compat.CuriosCompat;
import com.example.hell_yeah_stuff.network.PhantomStrikeSyncPayload;
import com.example.hell_yeah_stuff.registry.ModEnchantments;
import com.example.hell_yeah_stuff.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Серверная логика «Фантомной руки»: телепорт за спину цели.
 *
 * <p>Клиент только сообщает id цели из прицела; сервер сам проверяет всё:
 * зачарование на накидке, кулдаун ({@link #COOLDOWN_TICKS}), дальность
 * ({@link #RANGE}), живость цели. Телепорт — на {@code 1.2} блока позади
 * направления взгляда цели, игрок смотрит цели в спину. Позиция поднимается
 * на 1–2 блока, если упирается в пол/потолок.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class PhantomStrikeHandler {

    /** Дальность до цели (блоков, во всех направлениях). */
    public static final double RANGE = 35.0D;
    /** Базовый кулдаун способности (тиков): 20 секунд. */
    public static final int COOLDOWN_TICKS = 20 * 20;
    /** Сокращение кулдауна за уровень зачарования (тиков): −5 секунд. */
    private static final int COOLDOWN_REDUCTION_PER_LEVEL = 5 * 20;
    /** Дистанция позади цели, на которую встаёт игрок. */
    private static final double BEHIND_OFFSET = 1.2D;

    /** Кулдауны по игрокам (сервер): тики до готовности. */
    private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Integer left = COOLDOWN.get(player.getUUID());
        if (left != null) {
            if (left <= 1) {
                COOLDOWN.remove(player.getUUID());
            } else {
                COOLDOWN.put(player.getUUID(), left - 1);
            }
        }
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        COOLDOWN.remove(event.getEntity().getUUID());
    }

    /** Тики до готовности (0 — готова). */
    public static int remaining(ServerPlayer player) {
        return COOLDOWN.getOrDefault(player.getUUID(), 0);
    }

    /** Кулдаун держится на сервере — клиентский счётчик только для маркера. */
    public static void tryServerPhantomStrike(ServerPlayer player, int targetId) {
        int remaining = remaining(player);
        if (remaining > 0) {
            sync(player, remaining);
            return;
        }
        ItemStack cloak = CuriosCompat.findCurioInSlot(player, CuriosCompat.BACK_SLOT,
                ModItems.STEALTH_CLOAK.get());
        int level = cloak.isEmpty() ? 0 : ModEnchantments.level(cloak, ModEnchantments.PHANTOM_STRIKE);
        if (level <= 0) {
            sync(player, 0);
            return;
        }
        Entity found = player.level().getEntity(targetId);
        if (!(found instanceof LivingEntity target) || target == player
                || !target.isAlive() || target.isSpectator()
                || target.level() != player.level()
                || target.distanceToSqr(player) > RANGE * RANGE) {
            sync(player, 0);
            return;
        }
        // Стена между игроком и целью: рейкаст по непрозрачным блокам.
        Vec3 eye = player.getEyePosition();
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eye, target.getEyePosition(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (blockHit.getType() != HitResult.Type.MISS
                && blockHit.getLocation().distanceToSqr(eye)
                        < eye.distanceToSqr(target.getEyePosition()) - 0.25D) {
            sync(player, 0);
            return;
        }

        // Точка за спиной цели: против её горизонтального взгляда.
        Vec3 look = target.getLookAngle();
        Vec3 hor = new Vec3(look.x, 0.0D, look.z);
        hor = hor.lengthSqr() < 1.0E-4D
                ? Vec3.directionFromRotation(0.0F, target.getYRot()).normalize()
                : hor.normalize();
        double x = target.getX() - hor.x * BEHIND_OFFSET;
        double z = target.getZ() - hor.z * BEHIND_OFFSET;
        double y = target.getY();
        // Подъём до свободного места: телепорт в блок недопустим.
        for (int up = 0; up <= 2; up++) {
            Vec3 at = new Vec3(x, y + up, z);
            if (player.level().noCollision(player,
                    player.getBoundingBox().move(at.x - player.getX(), at.y - player.getY(), at.z - player.getZ()))) {
                y += up;
                x = at.x;
                z = at.z;
                break;
            }
            if (up == 2) {
                sync(player, 0); // некуда встать — способность не тратится
                return;
            }
        }

        // Игрок встаёт лицом в спину цели: тот же yaw, что у цели.
        float yaw = (float) Math.toDegrees(Math.atan2(-hor.x, hor.z));
        player.connection.teleport(x, y, z, yaw, 0.0F);
        player.fallDistance = 0.0F;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);

        // Уровень зачарования сокращает кулдаун: 20 / 15 / 10 секунд.
        int cooldown = Math.max(0, COOLDOWN_TICKS - (level - 1) * COOLDOWN_REDUCTION_PER_LEVEL);
        COOLDOWN.put(player.getUUID(), cooldown);
        sync(player, cooldown);
    }

    private static void sync(ServerPlayer player, int remainingTicks) {
        PacketDistributor.sendToPlayer(player, new PhantomStrikeSyncPayload(remainingTicks));
    }

    private PhantomStrikeHandler() {}
}
