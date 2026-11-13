package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.client.ModKeyMappings;
import com.example.hell_yeah_stuff.compat.CuriosCompat;
import com.example.hell_yeah_stuff.registry.ModEnchantments;
import com.example.hell_yeah_stuff.registry.ModItems;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Клиент «Фантомной руки»: маркер над целью и счётчик кулдауна.
 *
 * <p>Маркер — ромб (спрайт {@code textures/entity/phantom_strike_marker.png},
 * билборд лицом к камере) и строка с названием бинда шрифтом майнкрафта.
 * Показывается только когда способность ГОТОВА и цель из прицела жива и в
 * {@code RANGE} — то есть маркер сам и есть индикатор готовности.
 * Кулдаун считает сервер и присылает пакетом; здесь он лишь тикает вниз.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID, value = Dist.CLIENT)
public final class PhantomStrikeClient {

    private static final ResourceLocation MARKER_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            HellYeahStuffMod.MODID, "textures/entity/phantom_strike_marker.png");
    /** Полуразмер ромба (блоков). */
    private static final float MARKER_HALF = 0.44F;
    /** Отступ ромба над головой цели. */
    private static final float MARKER_Y_OFFSET = 0.35F;
    /** Масштаб шрифта бинда (как у табличек с ником; 0.05 / 1.5).
     *  Y отрицательный при рисовании — как в ванилле. */
    private static final float TEXT_SCALE = 0.0333F;

    /** Оставшийся кулдаун (тики) — присылает сервер. */
    private static int cooldownTicks;

    public static void setCooldown(int remaining) {
        cooldownTicks = remaining;
    }

    public static boolean isReady() {
        return cooldownTicks <= 0;
    }

    /** Накидка с зачарованием надета и способность готова. */
    private static boolean isAvailable(Player player) {
        ItemStack cloak = CuriosCompat.findCurioInSlot(player, CuriosCompat.BACK_SLOT,
                ModItems.STEALTH_CLOAK.get());
        return isReady() && !cloak.isEmpty()
                && ModEnchantments.level(cloak, ModEnchantments.PHANTOM_STRIKE) > 0;
    }

    /**
     * Цель из прицела: живой игрок/моб на луче взгляда в {@code RANGE}.
     *
     * <p>Ванильный {@code crosshairPickEntity} ищет цель только в пределах
     * 4.5–6 блоков ({@code getPickRange()}), поэтому дальность способности
     * не работала — рейкаст свой, на всю дальность. Луч обрезается первым
     * непрозрачным полным блоком: сквозь стены цели нет.
     */
    public static LivingEntity currentTarget(Player player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        double range = 35.0D;
        Vec3 start = player.getEyePosition();
        Vec3 view = player.getLookAngle();
        Vec3 end = start.add(view.scale(range));

        BlockHitResult blockHit = mc.level.clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double blockDist = blockHit.getType() == HitResult.Type.MISS
                ? range
                : blockHit.getLocation().distanceTo(start);

        Vec3 entityEnd = start.add(view.scale(Math.min(range, blockDist)));
        AABB box = player.getBoundingBox().expandTowards(view.scale(Math.min(range, blockDist))).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(mc.level, player, start, entityEnd, box,
                e -> e instanceof LivingEntity living && e != player
                        && living.isAlive() && !living.isSpectator());
        if (hit == null || !(hit.getEntity() instanceof LivingEntity living)) return null;
        if (living.level() != player.level()) return null;
        if (living.distanceToSqr(player) > range * range) return null;
        return living;
    }

    @SubscribeEvent
    static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        if (cooldownTicks > 0) {
            cooldownTicks--;
        }
    }

    @SubscribeEvent
    static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player player = mc.player;
        if (level == null || player == null) {
            return;
        }
        LivingEntity target = currentTarget(player);
        if (target == null || !isAvailable(player)) {
            return;
        }

        float pt = mc.getTimer().getGameTimeDeltaPartialTick(true);
        // Маркер на ПЕРЕДНЕЙ поверхности цели: центр тела, сдвиг по её взгляду.
        Vec3 look = target.getLookAngle();
        Vec3 hor = new Vec3(look.x, 0.0D, look.z);
        hor = hor.lengthSqr() < 1.0E-4D
                ? Vec3.directionFromRotation(0.0F, target.getYRot()).normalize()
                : hor.normalize();
        Vec3 pos = target.getPosition(pt)
                .add(0.0D, target.getBbHeight() * 0.5D, 0.0D)
                .add(hor.scale(target.getBbWidth() * 0.5D + 0.15D));
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(pos));

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
        // Билборд: кватернион камеры (как у табличек с ником) — текст всегда прям.
        poseStack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());

        // Ромб: свой render type — без проверки глубины и без отсечения
        // граней: метка видна всегда, поверх моба и сквозь стены.
        VertexConsumer vc = buffer.getBuffer(Shards.MARKER);
        var pose = poseStack.last();
        vertex(vc, pose, -MARKER_HALF, MARKER_HALF, 0.0F, 0.0F, light);
        vertex(vc, pose, MARKER_HALF, MARKER_HALF, 1.0F, 0.0F, light);
        vertex(vc, pose, MARKER_HALF, -MARKER_HALF, 1.0F, 1.0F, light);
        vertex(vc, pose, -MARKER_HALF, -MARKER_HALF, 0.0F, 1.0F, light);

        // Бинд шрифтом майнкрафта под ромбом. Масштаб как у ванильных
        // табличек: Y отрицательный — текст разворачивается к камере,
        // положительный X не зеркалит.
        String key = ModKeyMappings.PHANTOM_STRIKE_KEY.getTranslatedKeyMessage().getString();
        if (!key.isEmpty()) {
            poseStack.translate(0.0D, -MARKER_HALF - 0.15D, 0.0D);
            poseStack.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
            mc.font.drawInBatch(key, -mc.font.width(key) / 2.0F, 0.0F,
                    0xFFFFFFFF, false, poseStack.last().pose(), buffer,
                    net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH,
                    0, light);
        }
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose,
                               float x, float y, float u, float v, int light) {
        vc.addVertex(pose, x, y, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    /**
     * Шарды для render type метки: копия ванильного text_see_through
     * (шейдер текста, полупрозрачность, {@code NO_DEPTH_TEST} — видна сквозь
     * стены), но с {@code NO_CULL}: у textSeeThrough отсечение включено, и
     * квад с кватернионом камеры отрисовался наизнанку — метка пропадала.
     * Доступ к шардам только из наследника {@link RenderStateShard}.
     */
    private static final class Shards extends net.minecraft.client.renderer.RenderStateShard {

        static final RenderType MARKER = RenderType.create(
                "hys_phantom_marker",
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_TEXT_SEE_THROUGH_SHADER)
                        .setTextureState(new TextureStateShard(MARKER_TEXTURE, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setLightmapState(LIGHTMAP)
                        .setDepthTestState(NO_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .createCompositeState(false));

        private Shards() {
            super("hys_marker_shards", () -> {}, () -> {});
        }
    }

    private PhantomStrikeClient() {}
}
