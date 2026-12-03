package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.config.HolsterItemConfig;
import com.example.hell_yeah_stuff.item.MalachiteTapangaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Малахитовая тапанга в кобуре — отдельный слой, потому что у неё своя
 * текстура ({@code malachite_tapanga_holster_*}) и своя «физика».
 *
 * <p>Обычные предметы кобуры рисует {@link HolsterRenderLayer} контекстом
 * вторичной руки. Тапанге этого мало: в модели предмета контекст
 * {@link ItemDisplayContext#NONE} отдан текстуре кобуры (см.
 * {@code models/item/malachite_tapanga*.json}), поэтому здесь рендер идёт
 * именно этим контекстом — рука/инвентарь продолжают брать свои текстуры.
 *
 * <p><b>Физика.</b> Как у плаща ({@code CapeLayer}), но с повышенной
 * гравитацией: отклонение считается по тем же дельтам движения и повороту
 * тела, что у плаща, и умножается на {@link #GRAVITY} — предмет «падает»
 * вниз быстрее и резче качается на бегу. Поза (позиция и базовые повороты)
 * по-прежнему из {@link HolsterItemConfig}, физика лишь добавляет к ней
 * наклон — правка конфига не ломает качание.
 *
 * <p><b>Роба не скрывает тапангу.</b> {@link HolsterRenderLayer} при надетой
 * накидке предметы не рисует; здесь такой проверки нет — по спецификации
 * тапанга остаётся на бедре и в робе.
 */
public class TapangaHolsterLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    /** Контекст, отданный в модели текстуре кобуры. */
    private static final ItemDisplayContext HOLSTER_CONTEXT = ItemDisplayContext.NONE;
    /** Зеркало display-трансформа: у кобуры своя текстура, зеркалить нечего. */
    private static final boolean HOLSTER_MIRROR = false;

    /** Базовый масштаб для тапанги, вручную назначенной другой категории. */
    private static final float DEFAULT_SCALE = 0.7F;
    // template_tapanga_handheld: масштаб по Z; поправка на холст по X/Y применяется ниже.
    private static final float FIRST_PERSON_SCALE = 0.68F;
    private static final float THIRD_PERSON_SCALE = 0.85F;

    /**
     * Повышенная гравитация: качели плаща усиливаются в 1.5 раза — предмет
     * тяжелее, поэтому сильнее уходит вниз и резче возвращается.
     */
    private static final float GRAVITY = 1.5F;

    /** Пределы наклона, чтобы при падении и беге предмет не кувыркался. */
    private static final float MIN_PITCH = -20.0F;
    private static final float MAX_PITCH = 45.0F;
    private static final float MAX_ROLL = 30.0F;

    /**
     * Доля углов плаща, которую берёт тапанга. Плащ качается на десятки
     * градусов вокруг собственной оси; предмету на бедре столько не нужно —
     * иначе он при беге улетает в сторону от ноги.
     */
    private static final float SWAY_SCALE = 0.25F;

    public TapangaHolsterLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack holstered = ClientHolsterData.get(player.getUUID());
        if (!(holstered.getItem() instanceof MalachiteTapangaItem)) {
            return; // не тапанга — этим занимается HolsterRenderLayer
        }
        // Накидка тапангу НЕ скрывает (требование спецификации), но обычная
        // невидимость — скрывает: призрак накидки оставляет предмет видимым.
        if (player.isInvisible() && !StealthCloakHandler.isGhost(player)) {
            return;
        }

        float[] pose = HolsterItemConfig.poseFor(holstered);
        float[] sway = capeSway(player, partialTick);

        poseStack.pushPose();
        // Якорь к телу: поворот и наклон корпуса учитываются, как в кобуре.
        this.getParentModel().body.translateAndRotate(poseStack);
        poseStack.translate(pose[0], pose[1], pose[2]);
        // Базовый поворот — из конфига, качание — сверху.
        poseStack.mulPose(Axis.YP.rotationDegrees(pose[3]));
        poseStack.mulPose(Axis.XP.rotationDegrees(pose[4] + sway[0]));
        poseStack.mulPose(Axis.ZP.rotationDegrees(pose[5] + sway[1]));
        float scale = DEFAULT_SCALE;
        if (HolsterItemConfig.isLargeItem(holstered)) {
            scale = HolsterRenderLayer.handContextFor(player) == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                    ? FIRST_PERSON_SCALE : THIRD_PERSON_SCALE;
        }
        poseStack.scale(scale, scale, scale);
        // Спрайт 32×32: нижние левые 16×16 занимают четверть модели.
        // Совмещаем центр этой четверти с якорем бедра и возвращаем размер пикселя.
        poseStack.translate(0.5F, 0.5F, 0.0F);
        poseStack.scale(2.0F, 2.0F, 1.0F);
        // Владелец передаётся как сущность — предикат заряда считается по
        // стеку, поэтому стадия текстуры выбирается и в кобуре тоже.
        Minecraft.getInstance().getItemRenderer().renderStatic(
                player,
                holstered,
                HOLSTER_CONTEXT,
                HOLSTER_MIRROR,
                poseStack,
                buffer,
                player.level(),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                player.getId() + HOLSTER_CONTEXT.ordinal());
        poseStack.popPose();
    }

    /**
     * Качание «как у плаща, но тяжелее».
     *
     * <p>Математика взята у {@code CapeLayer}: те же дельты положения
     * ({@code xCloak - x} и т.д.), тот же поворот тела, та же покачка шага.
     * Отличия — множители:
     * <ul>
     *   <li>{@link #GRAVITY} — повышенная гравитация: предмет тяжелее, поэтому
     *       сильнее уходит вниз и резче возвращается;</li>
     *   <li>{@link #SWAY_SCALE} — доля углов плаща: предмету на бедре полный
     *       размах не нужен, иначе он улетает от ноги.</li>
     * </ul>
     *
     * @return {@code {pitchSway, rollSway}} в градусах
     */
    private static float[] capeSway(AbstractClientPlayer player, float partialTick) {
        double dx = Mth.lerp(partialTick, player.xCloakO, player.xCloak)
                - Mth.lerp(partialTick, player.xo, player.getX());
        double dy = Mth.lerp(partialTick, player.yCloakO, player.yCloak)
                - Mth.lerp(partialTick, player.yo, player.getY());
        double dz = Mth.lerp(partialTick, player.zCloakO, player.zCloak)
                - Mth.lerp(partialTick, player.zo, player.getZ());
        float bodyRot = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        double sin = Mth.sin(bodyRot * (float) (Math.PI / 180.0));
        double cos = -Mth.cos(bodyRot * (float) (Math.PI / 180.0));

        // Вертикаль: падение/прыжок тянет предмет вниз (как плащ — вверх).
        float vertical = (float) dy * 10.0F;
        vertical = Mth.clamp(vertical, -6.0F, 32.0F);
        // Вперёд/назад: разгон по направлению тела отклоняет предмет.
        float forward = (float) (dx * sin + dz * cos) * 100.0F;
        forward = Mth.clamp(forward, 0.0F, 150.0F);
        // В сторону: боковое смещение даёт крен.
        float sideways = (float) (dx * cos - dz * sin) * 100.0F;
        sideways = Mth.clamp(sideways, -20.0F, 20.0F);

        // Покачка шага — та же частота, что у плаща.
        float bob = Mth.lerp(partialTick, player.oBob, player.bob);
        vertical += Mth.sin(Mth.lerp(partialTick, player.walkDistO, player.walkDist) * 6.0F)
                * 32.0F * bob;
        if (player.isCrouching()) {
            vertical += 25.0F;
        }

        // Углы плаща → доля тапанги, затем повышенная гравитация.
        float pitchSway = (6.0F + forward / 2.0F + vertical) * SWAY_SCALE * GRAVITY;
        float rollSway = (sideways / 2.0F) * SWAY_SCALE * GRAVITY;
        return new float[] {
                Mth.clamp(pitchSway, MIN_PITCH, MAX_PITCH),
                Mth.clamp(rollSway, -MAX_ROLL, MAX_ROLL)
        };
    }
}
