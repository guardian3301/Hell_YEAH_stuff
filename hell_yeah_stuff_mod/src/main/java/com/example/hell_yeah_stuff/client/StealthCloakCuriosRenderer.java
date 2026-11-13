package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.registry.ModItems;
import com.mojang.logging.LogUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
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
 * <p>Рендер: модель внутренней брони, скопированная поза от родительской
 * модели игрока + хелперы Curios ({@code translateIfSneaking},
 * {@code rotateIfSneaking}, {@code followBodyRotations}) — приседание и
 * анимация учитываются. Масштаб {@code 1.05} — накидка лежит поверх брони
 * без z-fighting. Видимы тело и капюшон (голова); в состоянии призрака
 * накидка рисуется полупрозрачно.
 */
public final class StealthCloakCuriosRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            HellYeahStuffMod.MODID, "textures/models/armor/stealth_cloak_layer_1.png");
    /** Накидка поверх брони: множитель модели поверх раздувания 1.0 px
     *  внешней брони — итог 1.05 px от тела. */
    private static final float SCALE = 1.05F;
    /** Микроподъём рукавов (px), чтобы убрать совпадающие грани на плечах. */
    private static final float SHOULDER_LIFT = 0.03F;
    /** Альфа призрака: 0x66 / 0xFF ≈ 0.4. */
    private static final int GHOST_COLOR = 0x66FFFFFF;

    private static HumanoidModel<LivingEntity> model;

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
            // Внешняя броня: раздувание 1.0 px — как у нагрудника; scale 1.05
            // добавляет сверху 0.05 px, чтобы накидка лежала ПОВЕРХ брони.
            model = new HumanoidModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        }
        // Поза: копия от родительской модели игрока + повороты тела.
        // translateIfSneaking/rotateIfSneaking НЕ вызываются: приседание уже
        // внутри скопированной позы, повторное применение отрывало накидку
        // от тела при приседании.
        if (parentModel instanceof HumanoidModel<?> humanoid) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            HumanoidModel<LivingEntity> parent = (HumanoidModel) humanoid;
            parent.copyPropertiesTo(model);
        }
        try {
            Class<?> rendererIf = Class.forName("top.theillusivec4.curios.api.client.ICurioRenderer");
            rendererIf.getMethod("followBodyRotations", LivingEntity.class, HumanoidModel[].class)
                    .invoke(null, entity, new HumanoidModel<?>[] {model});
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

        // Тело и капюшон — масштаб SCALE.
        poseStack.pushPose();
        poseStack.scale(SCALE, SCALE, SCALE);
        poseStack.translate(0.0F, 0.03F / 16.0F, 0.0F);
        model.setAllVisible(false);
        model.body.visible = true;
        model.head.visible = true; // капюшон: пиксели головы в v 0..15 листа
        VertexConsumer consumer = buffer.getBuffer(renderType);
        model.renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, color);
        poseStack.popPose();

        // Рукава — отдельным проходом и чуть приподняты: верхние грани
        // тела и рукавов совпадали по высоте и мерцали на плечах.
        // В призраке рукава НЕ рисуются: полупрозрачный рукав проходит
        // сквозь полупрозрачное тело (кубы пересекаются до центра торса) —
        // двойной слой на плечах не убрать смещением.
        if (!ghost) {
            poseStack.pushPose();
            poseStack.scale(SCALE, SCALE, SCALE);
            poseStack.translate(0.0F, SHOULDER_LIFT / 16.0F, 0.0F);
            model.setAllVisible(false);
            model.rightArm.visible = true;
            model.leftArm.visible = true; // рукава накидки
            consumer = buffer.getBuffer(renderType);
            model.renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, color);
            poseStack.popPose();
        }
    }

    private StealthCloakCuriosRenderer() {}
}
