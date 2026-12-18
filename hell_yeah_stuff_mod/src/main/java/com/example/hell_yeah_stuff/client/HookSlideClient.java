package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.entity.AcquelebristicHookEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import com.mojang.math.Axis;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "hell_yeah_stuff", value = Dist.CLIENT)
public final class HookSlideClient {
    private static final Set<AcquelebristicHookEntity> HOOKS = new HashSet<>();
    private HookSlideClient() {}

    @SubscribeEvent
    static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        HOOKS.clear();
    }

    @SubscribeEvent
    static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof AcquelebristicHookEntity hook) HOOKS.add(hook);
    }

    @SubscribeEvent
    static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof AcquelebristicHookEntity hook) HOOKS.remove(hook);
    }

    // The pose stack already includes the target's interpolated world position and renderer offset.
    @SubscribeEvent
    static void renderAttached(RenderLivingEvent.Post<?, ?> event) {
        var target = event.getEntity();
        for (var hook : HOOKS) {
            if (hook.isRemoved() || !hook.isAttached() || hook.target() != target || hook.stack().isEmpty()) continue;
            var pose = event.getPoseStack();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(event.getPartialTick(), target.yBodyRotO, target.yBodyRot)));
            // Anchor the item to the actual server-synchronized hit point, expressed relative
            // to the interpolated target origin. The old body-yaw approximation drifted on turns.
            pose.translate(hook.getX() - target.getX(), hook.getY() - target.getY(), hook.getZ() - target.getZ());
            pose.mulPose(Axis.XP.rotationDegrees(10.0F));
            Minecraft.getInstance().getItemRenderer().renderStatic(hook.stack(), ItemDisplayContext.FIXED,
                    event.getPackedLight(), OverlayTexture.NO_OVERLAY, pose, event.getMultiBufferSource(),
                    target.level(), hook.getId());
            pose.popPose();
        }
    }

    public static AcquelebristicHookEntity active(Player player) {
        for (var hook : HOOKS) {
            if (!hook.isRemoved() && hook.isSliding() && hook.owner() == player) return hook;
        }
        return null;
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Pre event) {
        if (!event.getEntity().level().isClientSide || event.getEntity() != Minecraft.getInstance().player) return;
        var hook = active(event.getEntity());
        if (hook != null) hook.tickClientSlide(event.getEntity());
    }
}