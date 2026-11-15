package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Слой надетой тактической кобуры: пояс по низу туловища, свисающий на бёдра.
 *
 * <p>Рисуется как броня — тем же типом рендера и той же моделью-торсом, — но на
 * своём удалении от тела ({@link HolsterArmorModel#OFFSET}, {@code 0.53}).
 * Порядок слоёв игрока поэтому такой: <b>тело → второй слой скина → кобура →
 * броня</b>.
 *
 * <p>Поза берётся целиком из родительской модели
 * ({@code HumanoidModel#copyPropertiesTo}): наклоны, присед, поворот корпуса и
 * размах рук приходят из {@code PlayerModel}, своих углов у слоя нет.
 *
 * <p>Видима одна часть: торс (пояс — нижняя часть с тремя пикселями ниже
 * торса). Остальное скрыто, чтобы слой не дублировал тело.
 *
 * <p>Слой включается только когда кобура реально надета в слот ремня: признак
 * приходит с сервера пакетом
 * {@link com.example.hell_yeah_stuff.network.HolsterSyncPayload} в
 * {@link ClientHolsterData#isWorn}.
 */
public class HolsterArmorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            HellYeahStuffMod.MODID, "textures/models/armor/tactical_holster_layer_1.png");

    private final HolsterArmorModel<AbstractClientPlayer> model;

    public HolsterArmorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                             EntityModelSet modelSet) {
        super(parent);
        this.model = new HolsterArmorModel<>(modelSet.bakeLayer(HolsterArmorModel.LAYER));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        // Кобура не надета — слоя нет вовсе (не путать с «надета, но пуста»).
        if (!ClientHolsterData.isWorn(player.getUUID())) return;
        // Призрак (клиентский флаг невидимости) не скрывает кобуру — она
        // рисуется полупрозрачно, как всё остальное.
        if (player.isInvisible() && !StealthCloakHandler.isGhost(player)) return;

        // Поза — от родительской модели: тот же наклон, присед и поворот корпуса.
        this.getParentModel().copyPropertiesTo(this.model);
        // Торс — пояс. Остальные части скрыты: голова, руки и ноги в этом слое не нужны.
        this.model.setAllVisible(false);
        this.model.body.visible = true;

        // Призрак: пояс кобуры полупрозрачный, как тело и броня.
        boolean ghost = StealthCloakHandler.isGhost(player);
        RenderType renderType = ghost
                ? RenderType.entityTranslucent(TEXTURE)
                : RenderType.armorCutoutNoCull(TEXTURE);
        int color = ghost ? StealthCloakHandler.GHOST_COLOR : -1;

        VertexConsumer consumer = buffer.getBuffer(renderType);
        this.model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, color);
    }
}
