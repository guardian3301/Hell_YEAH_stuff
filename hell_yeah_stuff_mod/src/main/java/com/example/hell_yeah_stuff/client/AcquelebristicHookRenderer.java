package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.entity.AcquelebristicHookEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

public final class AcquelebristicHookRenderer extends EntityRenderer<AcquelebristicHookEntity> {
    private final net.minecraft.client.renderer.entity.ItemRenderer items;
    public AcquelebristicHookRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
        items = context.getItemRenderer();
    }
    @Override public void render(AcquelebristicHookEntity hook, float yaw, float partialTick,
                                 PoseStack pose, MultiBufferSource buffers, int light) {
        if (!hook.isReturning()) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        items.renderStatic(hook.stack(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, hook.level(), hook.getId());
        pose.popPose();
        super.render(hook, yaw, partialTick, pose, buffers, light);
    }
    @Override public ResourceLocation getTextureLocation(AcquelebristicHookEntity hook) { return TextureAtlas.LOCATION_BLOCKS; }
}