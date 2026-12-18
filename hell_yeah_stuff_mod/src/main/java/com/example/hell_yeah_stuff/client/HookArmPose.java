package com.example.hell_yeah_stuff.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

public final class HookArmPose {
    public static final EnumProxy<HumanoidModel.ArmPose> SLIDE = new EnumProxy<>(
            HumanoidModel.ArmPose.class, false, (IArmPoseTransformer) (model, entity, arm) -> {
                var part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                part.xRot = -1.6F;
                part.yRot = arm == HumanoidArm.RIGHT ? -0.35F : 0.35F;
                part.zRot = 0;
            });

    private HookArmPose() {}
}