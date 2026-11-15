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
import net.neoforged.neoforge.client.event.RenderLivingEvent;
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

    /** Альфа призрака: 0x66 / 0xFF ≈ 0.4. */
    public static final int GHOST_COLOR = 0x66FFFFFF;

    /** Снятая на время призрачного рендера броня слота (EMPTY — слота нет). */
    public static ItemStack stashedArmor(EquipmentSlot slot) {
        ItemStack stashed = stashActive ? STASHED[slot.ordinal()] : null;
        return stashed == null || stashed.isEmpty() ? ItemStack.EMPTY : stashed;
    }

    /** Обёртка буфера призрака: альфа вершин умножается на 0.4. */
    public static MultiBufferSource ghostBuffer(MultiBufferSource parent) {
        return rt -> new GhostVertexConsumer(parent.getBuffer(rt), 0x66 / 255.0F);
    }

    /** Призрак на своей камере: накидка надета и флаг невидимости включён. */
    public static boolean isGhost(Player player) {
        return player.isInvisible() && isCloaked(player);
    }

    /**
     * Плечи брони (рукава нагрудника) скрыты у рендерящегося игрока —
     * читается миксином {@code HumanoidArmorLayerMixin}. Ставится на
     * {@code RenderLivingEvent.Pre} для каждого рендерящегося существа:
     * игрок с накидкой — скрыты, моб или игрок без накидки — обычный
     * рендер. Рендер однопоточный, статик безопасен.
     */
    public static boolean armorShouldersHidden;

    @SubscribeEvent
    static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        armorShouldersHidden = event.getEntity() instanceof Player player && isCloaked(player);
    }

    /** Накидка надета в любом слоте Curios (curios:back, accessories:back и
     *  прочие теги слотов) — поиск по всем слотам. */
    public static boolean isCloaked(Player player) {
        return !CuriosCompat.findCurio(player, ModItems.STEALTH_CLOAK.get()).isEmpty();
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
        MultiBufferSource buffer = ghostBuffer(event.getMultiBufferSource());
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

}
