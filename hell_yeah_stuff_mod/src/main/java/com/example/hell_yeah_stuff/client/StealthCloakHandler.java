package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.compat.CuriosCompat;
import com.example.hell_yeah_stuff.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Скрытная накидка — рендер.
 *
 * <p>Состояние «призрак» (Shift + накидка в слоте Curios «body») включается
 * клиентским флагом невидимости: сервер о нём не знает, поэтому
 * <ul>
 *   <li><b>другие игроки</b> — {@link RenderPlayerEvent.Pre} отменяется:
 *       игрока не видно вовсе;</li>
 *   <li><b>владелец</b> — ванильный призрак: игрок на клиенте добавляется в
 *       свою команду с {@code seeFriendlyInvisibles}, тело рисуется
 *       полупрозрачно. Накидка — через {@link StealthCloakCuriosRenderer}
 *       (тоже полупрозрачно).</li>
 * </ul>
 * Рука от первого лица: ванилла прячет её целиком, поэтому пустая главная
 * рука рисуется заново из того же кода трансформаций с альфа-обёрткой буфера.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID, value = Dist.CLIENT)
public final class StealthCloakHandler {

    /** Имя клиентской команды-призрака: видит дружеских невидимых. */
    private static final String GHOST_TEAM = "hys_ghost";

    /**
     * Броня, снятая на время призрачного рендера: ванилла рисует броню
     * независимо от невидимости — в призраке она заменяется
     * {@link StealthGhostArmorLayer}. Восстанавливается в Post.
     */
    private static final ItemStack[] STASHED = new ItemStack[EquipmentSlot.values().length];
    private static boolean stashActive;

    /** Призрак на своей камере: накидка надета и флаг невидимости включён. */
    public static boolean isGhost(Player player) {
        return player.isInvisible() && isCloaked(player);
    }

    /** Накидка надета в слоте Curios «body». */
    public static boolean isCloaked(Player player) {
        return !CuriosCompat.findCurioInSlot(player, CuriosCompat.BACK_SLOT,
                ModItems.STEALTH_CLOAK.get()).isEmpty();
    }

    /**
     * Флаг невидимости + команда-призрак. {@code isInvisibleTo(self)} в 1.21.1
     * всегда {@code true}, и тело не рисуется вовсе; команда с
     * {@code seeFriendlyInvisibles} делает {@code isInvisibleTo(self)} = false,
     * и ванилла рисует полупрозрачный призрак.
     */
    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        boolean ghost = player.isShiftKeyDown() && isCloaked(player);
        if (player.isInvisible() != ghost) {
            player.setInvisible(ghost);
        }
        PlayerTeam team = mc.level.getScoreboard().getPlayerTeam(GHOST_TEAM);
        boolean inTeam = team != null
                && mc.level.getScoreboard().getPlayersTeam(player.getScoreboardName()) == team;
        if (ghost && team == null) {
            team = mc.level.getScoreboard().addPlayerTeam(GHOST_TEAM);
            team.setSeeFriendlyInvisibles(true);
        }
        if (ghost && !inTeam) {
            mc.level.getScoreboard().addPlayerToTeam(player.getScoreboardName(), team);
        } else if (!ghost && inTeam) {
            mc.level.getScoreboard().removePlayerFromTeam(player.getScoreboardName(), team);
        }
    }

    /**
     * Для остальных игроков — полная невидимость. Для себя — снять броню на
     * время рендера: её рисует {@link StealthGhostArmorLayer} полупрозрачно.
     */
    @SubscribeEvent
    static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player) {
            boolean ghost = player.isShiftKeyDown() && isCloaked(player);
            if (ghost && !stashActive) {
                stashActive = true;
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) continue;
                    STASHED[slot.ordinal()] = player.getItemBySlot(slot);
                    player.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            return;
        }
        if (player.isShiftKeyDown() && isCloaked(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        if (player != Minecraft.getInstance().player || !stashActive) return;
        stashActive = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stashed = STASHED[slot.ordinal()];
            if (stashed != null && !stashed.isEmpty()) {
                player.setItemSlot(slot, stashed);
            }
            STASHED[slot.ordinal()] = null;
        }
    }

    /**
     * Пустая главная рука в первом лице: при призраке ванилла её прячет —
     * рисуем заново тем же кодом трансформаций из {@code ItemInHandRenderer},
     * но через альфа-обёртку буфера. Руки с предметом не рисуются: ванилла
     * рендерит сам предмет.
     */
    @SubscribeEvent
    static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !isGhost(player)) return;
        if (!event.getItemStack().isEmpty()) return; // рука с предметом — рисуется только предмет
        if (event.getHand() == InteractionHand.OFF_HAND) return; // пустая вторая рука лишняя

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffer = new AlphaBufferSource(event.getMultiBufferSource(), 0.4F);
        int light = event.getPackedLight();
        HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND
                ? mc.options.mainHand().get()
                : mc.options.mainHand().get().getOpposite();
        boolean right = arm != HumanoidArm.LEFT;
        float f = right ? 1.0F : -1.0F;
        float equip = event.getEquipProgress();
        float swing = event.getSwingProgress();
        float f1 = Mth.sqrt(swing);
        float f2 = -0.3F * Mth.sin(f1 * (float) Math.PI);
        float f3 = 0.4F * Mth.sin(f1 * (float) (Math.PI * 2));
        float f4 = -0.4F * Mth.sin(swing * (float) Math.PI);
        poseStack.pushPose();
        poseStack.translate(f * (f2 + 0.64000005F), f3 + -0.6F + equip * -0.6F, f4 + -0.71999997F);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(f * 45.0F));
        float f5 = Mth.sin(swing * swing * (float) Math.PI);
        float f6 = Mth.sin(f1 * (float) Math.PI);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(f * f6 * 70.0F));
        poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(f * f5 * -20.0F));
        poseStack.translate(f * -1.0F, 3.6F, 3.5F);
        poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(f * 120.0F));
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(200.0F));
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(f * -135.0F));
        poseStack.translate(f * 5.6F, 0.0F, 0.0F);
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
        if (right) {
            renderer.renderRightHand(poseStack, buffer, light, player);
        } else {
            renderer.renderLeftHand(poseStack, buffer, light, player);
        }
        poseStack.popPose();
    }

    private StealthCloakHandler() {}

    /** Буфер, умножающий альфу вершин: призрачный рендер. */
    private record AlphaBufferSource(MultiBufferSource parent, float alpha)
            implements MultiBufferSource {

        @Override
        public VertexConsumer getBuffer(net.minecraft.client.renderer.RenderType renderType) {
            return new Wrap(parent.getBuffer(renderType), alpha);
        }

        private static final class Wrap implements VertexConsumer {
            private final VertexConsumer parent;
            private final float alpha;

            Wrap(VertexConsumer parent, float alpha) {
                this.parent = parent;
                this.alpha = alpha;
            }

            @Override
            public VertexConsumer setColor(int r, int g, int b, int a) {
                parent.setColor(r, g, b, Math.max(0, (int) (a * alpha)));
                return this;
            }

            @Override
            public VertexConsumer addVertex(float x, float y, float z) {
                parent.addVertex(x, y, z);
                return this;
            }

            @Override
            public VertexConsumer setUv(float u, float v) {
                parent.setUv(u, v);
                return this;
            }

            @Override
            public VertexConsumer setUv1(int u, int v) {
                parent.setUv1(u, v);
                return this;
            }

            @Override
            public VertexConsumer setUv2(int u, int v) {
                parent.setUv2(u, v);
                return this;
            }

            @Override
            public VertexConsumer setNormal(float x, float y, float z) {
                parent.setNormal(x, y, z);
                return this;
            }
        }
    }
}
