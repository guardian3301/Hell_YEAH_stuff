package com.example.hell_yeah_stuff.mixin.client;

import com.example.hell_yeah_stuff.client.StealthCloakHandler;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Плечи брони скрыты, когда на игроке накидка: рукава накидки заменяют
 * рукава брони. Ванилла рисует броню независимо от невидимости и
 * накидки — нагрудник рисует тело и оба рукава на своей модели
 * ({@code setPartVisibility}), поэтому в хвосте рукава гасятся.
 *
 * <p>Флаг выставляется в {@code StealthCloakHandler} на
 * {@code RenderLivingEvent.Pre} для каждого рендерящегося игрока: накидка
 * надета — плечи брони убираются, для мобов и игроков без накидки флаг
 * сбрасывается (рендер однопоточный, статик безопасен).
 */
@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerMixin {

    @Inject(
            method = "setPartVisibility(Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/world/entity/EquipmentSlot;)V",
            at = @At("TAIL")
    )
    private void hys$hideCloakShoulders(HumanoidModel<?> model, EquipmentSlot slot, CallbackInfo ci) {
        if (slot != EquipmentSlot.CHEST) return;
        if (!StealthCloakHandler.armorShouldersHidden) return;
        model.rightArm.visible = false;
        model.leftArm.visible = false;
    }
}
