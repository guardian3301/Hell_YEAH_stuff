package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.registry.ModItems;
import com.mojang.logging.LogUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Supplier;

/**
 * Рендер накидки из слота Curios «body» — рисует модель накидки на спине
 * игрока поверх брони.
 *
 * <p>Мод не имеет компайл-зависимости от Curios (весь интеграционный слой —
 * рефлексия, см. {@link com.example.hell_yeah_stuff.compat.CuriosCompat}), поэтому
 * {@code ICurioRenderer} реализуется динамическим прокси, а регистрация идёт
 * через {@code CuriosRendererRegistry.register(item, supplier)}.
 *
 * <p>Рендер: модель {@link StealthCloakModel} — ванильный скелет с раздуванием
 * по частям ({@link StealthCloakModel#OFFSET_BODY} для торса и капюшона,
 * {@link StealthCloakModel#OFFSET_ARM} для рукавов), поза копируется от
 * родительской модели игрока + хелперы Curios ({@code followBodyRotations}) —
 * приседание и анимация учитываются. Масштаба на {@code PoseStack} нет: он
 * раздвигал части от начала координат и накидка сползала с тела, поэтому
 * размер задан раздуванием кубов. Видимы тело и капюшон (голова) плюс рукава;
 * в состоянии призрака накидка рисуется полупрозрачно.
 */
public final class StealthCloakCuriosRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            HellYeahStuffMod.MODID, "textures/models/armor/stealth_cloak_layer_1.png");
    /** Альфа призрака: 0x66 / 0xFF ≈ 0.4. */
    private static final int GHOST_COLOR = 0x66FFFFFF;

    /**
     * Две модели: под нагрудником ({@link StealthCloakModel#LAYER}) и на голом
     * теле ({@link StealthCloakModel#LAYER_BARE}). Вторая тоньше — на руках
     * брони нет, и держать рукав на удалении {@code 1.0} px незачем.
     */
    private static StealthCloakModel<LivingEntity> model;
    private static StealthCloakModel<LivingEntity> bareModel;

    /** Регистрация прокси-рендерера в Curios (безопасно без Curios). */
    public static void register() {
        try {
            Class<?> registry = Class.forName("top.theillusivec4.curios.api.client.CuriosRendererRegistry");
            Class<?> rendererIf = Class.forName("top.theillusivec4.curios.api.client.ICurioRenderer");
            Object proxy = Proxy.newProxyInstance(rendererIf.getClassLoader(),
                    new Class<?>[] {rendererIf},
                    (proxyObj, method, args) -> {
                        if ("render".equals(method.getName()) && args != null && args.length >= 6) {
                            render(args[1], args[2], args[3], args[4], (Integer) args[5]);
                        }
                        return null;
                    });
            Method registerMethod = registry.getMethod("register", Item.class, Supplier.class);
            registerMethod.invoke(null, ModItems.STEALTH_CLOAK.get(), (Supplier<Object>) () -> proxy);
        } catch (Throwable t) {
            LogUtils.getLogger().warn("Curios renderer for stealth cloak not registered: {}", t.toString());
        }
    }

    /**
     * Тело рендера. Curios вызывает render(stack, slotContext, poseStack,
     * renderLayerParent, bufferSource, light, ...floats).
     */
    private static void render(Object slotContextObj, Object poseStackObj,
                               Object parentObj, Object bufferObj, int light) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity entity;
        try {
            entity = (LivingEntity) slotContextObj.getClass().getMethod("entity").invoke(slotContextObj);
        } catch (Throwable t) {
            return;
        }
        if (entity == null || entity instanceof ArmorStand) return;

        PoseStack poseStack = (PoseStack) poseStackObj;
        MultiBufferSource buffer = (MultiBufferSource) bufferObj;
        Model parentModel = ((net.minecraft.client.renderer.entity.RenderLayerParent<?, ?>) parentObj).getModel();

        if (model == null) {
            // Раздувание по частям: торс и рукава 1.03 — см. StealthCloakModel.
            model = new StealthCloakModel<>(mc.getEntityModels().bakeLayer(StealthCloakModel.LAYER));
            bareModel = new StealthCloakModel<>(mc.getEntityModels().bakeLayer(StealthCloakModel.LAYER_BARE));
        }
        // Нагрудник — причина тонкой версии накидки: с ним рукав держится на
        // 1.03 px (в прилипку к броне с зазором 0.03), без него садится к
        // скину (0.28) и становится заметно тоньше. Проверяется занятость
        // слота CHEST, а не `instanceof ArmorItem`: элитры и модовые
        // нагрудники тоже рисуются вокруг торса, и тонкая накидка проткнула
        // бы их.
        boolean armored = !entity.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        StealthCloakModel<LivingEntity> active = armored ? model : bareModel;
        // Поза: копия от родительской модели игрока + повороты тела.
        // translateIfSneaking/rotateIfSneaking НЕ вызываются: приседание уже
        // внутри скопированной позы, повторное применение отрывало накидку
        // от тела при приседании.
        if (parentModel instanceof HumanoidModel<?> humanoid) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            HumanoidModel<LivingEntity> parent = (HumanoidModel) humanoid;
            parent.copyPropertiesTo(active);
        }
        try {
            Class<?> rendererIf = Class.forName("top.theillusivec4.curios.api.client.ICurioRenderer");
            rendererIf.getMethod("followBodyRotations", LivingEntity.class, HumanoidModel[].class)
                    .invoke(null, entity, new HumanoidModel<?>[] {active});
        } catch (Throwable ignored) {
            // Версия Curios без хелперов — рендер продолжается без них.
        }
        boolean ghost = entity instanceof Player p
                && p == mc.player
                && StealthCloakHandler.isGhost(p);
        RenderType renderType = ghost
                ? RenderType.entityTranslucent(TEXTURE)
                : RenderType.entityCutoutNoCull(TEXTURE);
        int color = ghost ? GHOST_COLOR : -1;

        // Тело и капюшон. Масштаба нет — размер задан раздуванием кубов в
        // StealthCloakModel, поэтому накидка сидит по телу, а не сползает.
        active.setAllVisible(false);
        active.body.visible = true;
        active.head.visible = true; // капюшон: голова в u 0..32, v 0..16 листа
        VertexConsumer consumer = buffer.getBuffer(renderType);
        active.renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, color);

        // Рукава. Верхние грани торса и рукавов в мире лежат на одной высоте,
        // поэтому при одинаковом раздувании они бы совпали и мерцали на
        // плечах. Здесь это разведено: пивот рукава поднят на ARM_LIFT, а
        // зазор выровнен с торсом (1.03 — в прилипку к броне с шагом 0.03).
        // В призраке рукава НЕ рисуются: полупрозрачный рукав проходит
        // сквозь полупрозрачное тело, двойной слой на плечах смещением
        // не убрать.
        if (!ghost) {
            active.setAllVisible(false);
            active.rightArm.visible = true;
            active.leftArm.visible = true; // рукава накидки
            consumer = buffer.getBuffer(renderType);
            active.renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, color);
        }
    }

    private StealthCloakCuriosRenderer() {}
}
