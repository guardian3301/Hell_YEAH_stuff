package com.example.hell_yeah_stuff.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public final class HookClientExtensions implements IClientItemExtensions {
    @Override public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        var hook = entity instanceof Player player ? HookSlideClient.active(player) : null;
        return hook != null && hook.slideHand() == hand ? HookArmPose.SLIDE.getValue() : HumanoidModel.ArmPose.ITEM;
    }
    @Override public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
            ItemStack stack, float partialTick, float equip, float swing) {
        var hook = HookSlideClient.active(player);
        if (hook == null || SyringeClientExtensions.armFor(player, hook.slideHand()) != arm) return false;
        SyringeClientExtensions.applyItemArmTransform(pose, arm, equip);
        pose.translate(0, 0.25D, -0.15D);
        pose.mulPose(Axis.XP.rotationDegrees(-35));
        return true;
    }
}