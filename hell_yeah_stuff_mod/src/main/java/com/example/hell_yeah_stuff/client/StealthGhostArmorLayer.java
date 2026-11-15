package com.example.hell_yeah_stuff.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Броня в состоянии призрака: ванилла рисует броню независимо от
 * невидимости (получалась непрозрачная броня на призрачном теле), поэтому
 * слоты брони на время рендера опустошает {@link StealthCloakHandler}, а эта
 * прослойка рисует надетую броню полупрозрачно.
 *
 * <p>Логика полностью повторяет ванильный {@code HumanoidArmorLayer}: модель
 * внутренняя (штаны, раздувание 0.5) или внешняя (остальное, 1.0), текстуры
 * и окраска через NeoForge-хуки ({@code ClientHooks.getArmorTexture},
 * {@code getArmorLayerTintColor} — поддерживает крашеную кожу), сплайсится
 * {@code setupModelAnimations}. RenderType {@code entityTranslucent} с
 * альфой 0.4 вместо cutout — прозрачность.
 */
public class StealthGhostArmorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    /** Альфа призрака: 0x66 / 0xFF ≈ 0.4. */
    private static final int GHOST_ALPHA = 0x66;

    private static final EquipmentSlot[] GHOST_ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final HumanoidModel<AbstractClientPlayer> inner;
    private final HumanoidModel<AbstractClientPlayer> outer;

    public StealthGhostArmorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                                  EntityModelSet modelSet) {
        super(parent);
        this.inner = new HumanoidModel<>(modelSet.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        this.outer = new HumanoidModel<>(modelSet.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player != Minecraft.getInstance().player) return; // остальные игрока не видят
        if (!StealthCloakHandler.isGhost(player)) return;

        // Шлем, поножи и сапоги — из снятой на время рендера брони (слоты
        // в рендере пустые). Нагрудник намеренно не рисуется: торс накидки
        // (1.03 px) снаружи него, полупрозрачные грани дали бы двойной слой.
        for (EquipmentSlot slot : GHOST_ARMOR_SLOTS) {
            ItemStack stack = StealthCloakHandler.stashedArmor(slot);
            if (!(stack.getItem() instanceof ArmorItem armorItem)) continue;
            if (armorItem.getEquipmentSlot() != slot) continue;

            boolean usesInner = slot == EquipmentSlot.LEGS;
            HumanoidModel<AbstractClientPlayer> model = usesInner ? this.inner : this.outer;
            this.getParentModel().copyPropertiesTo(model);
            setPartVisibility(model, slot);

            var extensions = net.neoforged.neoforge.client.extensions.common.IClientItemExtensions.of(stack);
            extensions.setupModelAnimations(player, stack, slot, model,
                    limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);

            ArmorMaterial material = armorItem.getMaterial().value();
            int fallbackColor = extensions.getDefaultDyeColor(stack);
            List<ArmorMaterial.Layer> layers = material.layers();
            for (int layerIdx = 0; layerIdx < layers.size(); layerIdx++) {
                ArmorMaterial.Layer layer = layers.get(layerIdx);
                int tint = extensions.getArmorLayerTintColor(stack, player, layer, layerIdx, fallbackColor);
                if (tint == 0) continue;
                var texture = net.neoforged.neoforge.client.ClientHooks.getArmorTexture(
                        player, stack, layer, usesInner, slot);
                // Призрачная альфа поверх цвета слоя (окрашенная кожа остаётся крашеной).
                int color = (tint & 0x00FFFFFF) | (GHOST_ALPHA << 24);
                VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
                model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, color);
            }
        }
    }

    /** Видимость частей по слоту — как в ванильном HumanoidArmorLayer. */
    private static void setPartVisibility(HumanoidModel<AbstractClientPlayer> model, EquipmentSlot slot) {
        model.setAllVisible(false);
        switch (slot) {
            case HEAD -> model.head.visible = true;
            case CHEST -> {
                model.body.visible = true;
                model.rightArm.visible = true;
                model.leftArm.visible = true;
            }
            case LEGS -> {
                model.body.visible = true;
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            case FEET -> {
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            default -> {
            }
        }
    }
}
