package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.config.HolsterItemConfig;
import com.example.hell_yeah_stuff.item.MalachiteTapangaItem;
import com.example.hell_yeah_stuff.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = HellYeahStuffMod.MODID, value = Dist.CLIENT)
public final class TapangaGlints {
    private static final double MAX_WALK_SPEED = 0.25; // блоков за тик
    // Вспышка случается раз в 10 тиков независимо от заряда;
    // заряд задаёт только число искр в ней (1–3).
    private static final int BURST_CHANCE_DENOMINATOR = 10;
    // Разброс искр вдоль пояса при ношении в кобуре: 5 пикселей модели.
    private static final double HOLSTER_SPREAD_PX = 5.0;
    private static final double MODEL_PIXEL = 1.0 / 16.0;
    /**
     * Рост модели в первом лице: {@code scale} перспективы выросла с 1.4 до
     * 1.9, поэтому линия клинка удлиняется ровно во столько же раз.
     */
    private static final double FIRST_PERSON_SCALE_RATIO = 1.9 / 1.4;
    /** Модель поднята на 1.25 пикселя — искры идут за ней. */
    private static final double FIRST_PERSON_RAISE = 1.25 * MODEL_PIXEL;
    /** Сдвиг к центру экрана на 1 пиксель (translation.x 1 → 0). */
    private static final double FIRST_PERSON_CENTER_SHIFT = 1.0 * MODEL_PIXEL;

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        for (AbstractClientPlayer player : mc.level.players()) {
            if (!player.isAlive()
                    || player.isSpectator() || player.isInvisible() || player.isSprinting()
                    || !player.onGround() || player.isPassenger() || player.getAbilities().flying
                    || mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(player.position()) > 32 * 32) continue;
            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;
            if (dx * dx + dz * dz > MAX_WALK_SPEED * MAX_WALK_SPEED) continue;

            int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            handGlints(player, player.getMainHandItem(), side);
            handGlints(player, player.getOffhandItem(), -side);
            ItemStack holstered = ClientHolsterData.get(player.getUUID());
            int holsterBurst = burstSize(player, holstered);
            if (holsterBurst > 0) {
                float[] pose = HolsterItemConfig.poseFor(holstered);
                double left = Math.max(0.22, Math.abs(pose[0]));
                Vec3 belt = bodyOffset(player, -left, -pose[2], player.getBbHeight() * 0.83 - pose[1]);
                // Разброс идёт вдоль пояса, то есть по горизонтали корпуса.
                Vec3 alongBelt = beltAxis(player);
                double halfSpread = HOLSTER_SPREAD_PX * MODEL_PIXEL * 0.5;
                for (int i = 0; i < holsterBurst; i++) {
                    emitAlong(player, belt, alongBelt, halfSpread);
                }
            }
        }
    }

    private static void handGlints(AbstractClientPlayer player, ItemStack stack, int side) {
        int burst = burstSize(player, stack);
        if (burst == 0) return;
        double along = 0.5 + 0.5 * player.getRandom().nextDouble();
        Minecraft mc = Minecraft.getInstance();
        Vec3 blade;
        if (mc.getCameraEntity() == player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 forward = player.getLookAngle();
            Vec3 up = player.getUpVector(1.0F);
            Vec3 right = forward.cross(up);
            // Оси камеры: right — в сторону главной руки, up — вверх, forward — вперёд.
            // После правки display-трансформа перспективы (scale 1.4 → 1.9, подъём
            // на 1.25 px, сдвиг к центру на 1 px) клинок стал длиннее в
            // FIRST_PERSON_SCALE_RATIO раз и целиком уехал вместе с моделью:
            // прежние смещения растягиваются, сверху добавляются дельта подъёма
            // и сдвиг к центру (он всегда против стороны руки).
            blade = player.getEyePosition()
                    .add(right.scale(side * ((0.26 + 0.12 * along) * FIRST_PERSON_SCALE_RATIO
                            - FIRST_PERSON_CENTER_SHIFT)))
                    .add(forward.scale((0.38 + 0.38 * along) * FIRST_PERSON_SCALE_RATIO))
                    .add(up.scale((-0.34 + 0.39 * along) * FIRST_PERSON_SCALE_RATIO
                            + FIRST_PERSON_RAISE));
        } else {
            blade = bodyOffset(player, side * 0.36, 0.28 + 0.85 * along,
                    player.getBbHeight() * 0.58 + 0.12 * along);
        }
        for (int i = 0; i < burst; i++) {
            emit(player, blade);
        }
    }

    /**
     * Сколько искр выпустить в этой вспышке: 0 — вспышки нет.
     * Шанс вспышки от заряда не зависит, заряд задаёт лишь количество искр.
     */
    private static int burstSize(AbstractClientPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof MalachiteTapangaItem)) return 0;
        int charge = Mth.clamp(MalachiteTapangaItem.charge(stack), 0, MalachiteTapangaItem.MAX_CHARGE);
        if (charge == 0 || player.getRandom().nextInt(BURST_CHANCE_DENOMINATOR) != 0) return 0;
        return charge;
    }

    private static Vec3 bodyOffset(AbstractClientPlayer player, double right, double forward, double up) {
        double yaw = Math.toRadians(player.yBodyRot);
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        return player.position().add(-cos * right - sin * forward, up, -sin * right + cos * forward);
    }

    /** Горизонтальное направление пояса: слева направо относительно корпуса. */
    private static Vec3 beltAxis(AbstractClientPlayer player) {
        double yaw = Math.toRadians(player.yBodyRot);
        return new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
    }

    private static void emit(AbstractClientPlayer player, Vec3 origin) {
        var random = player.getRandom();
        player.level().addParticle(ModParticles.MALACHITE_GLINT.get(),
                origin.x + (random.nextDouble() - 0.5) * 0.04,
                origin.y + (random.nextDouble() - 0.5) * 0.04,
                origin.z + (random.nextDouble() - 0.5) * 0.04, 0, 0, 0);
    }

    /**
     * Искра со случайным смещением вдоль {@code axis} в пределах
     * {@code halfSpread} блоков. Полный разброс вдоль оси — {@code 2 * halfSpread};
     * перпендикулярный «разброс в глубину» не расширяет горизонталь.
     */
    private static void emitAlong(AbstractClientPlayer player, Vec3 origin, Vec3 axis, double halfSpread) {
        var random = player.getRandom();
        double slide = (random.nextDouble() * 2.0 - 1.0) * halfSpread;
        double depth = (random.nextDouble() * 2.0 - 1.0) * 0.02;
        player.level().addParticle(ModParticles.MALACHITE_GLINT.get(),
                origin.x + axis.x * slide - axis.z * depth,
                origin.y + (random.nextDouble() - 0.5) * 0.04,
                origin.z + axis.z * slide + axis.x * depth, 0, 0, 0);
    }

    private TapangaGlints() {}
}
