package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.item.MalachiteTapangaItem;
import com.example.hell_yeah_stuff.item.RailCrossbowItem;
import com.example.hell_yeah_stuff.item.SyringeEffects;
import com.example.hell_yeah_stuff.registry.ModEnchantments;
import com.example.hell_yeah_stuff.registry.ModEntities;
import com.example.hell_yeah_stuff.registry.ModItems;
import com.example.hell_yeah_stuff.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = HellYeahStuffMod.MODID, value = Dist.CLIENT)
public final class ClientSetup {

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(ModItems.MULTI_CROSSBOW.get(),
                    ResourceLocation.withDefaultNamespace("pull"),
                    (stack, level, entity, seed) -> CrossbowPullWindow.pull(entity, stack));
            ItemProperties.register(ModItems.MULTI_CROSSBOW.get(),
                    ResourceLocation.withDefaultNamespace("pulling"),
                    (stack, level, entity, seed) -> CrossbowPullWindow.isPulling(entity, stack) ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.MULTI_CROSSBOW.get(),
                    ResourceLocation.withDefaultNamespace("charged"),
                    (stack, level, entity, seed) -> CrossbowItem.isCharged(stack) ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.MULTI_CROSSBOW.get(),
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "explosive"),
                    (stack, level, entity, seed) -> {
                        ChargedProjectiles charged = stack.get(DataComponents.CHARGED_PROJECTILES);
                        return charged != null && charged.contains(ModItems.EXPLOSIVE_BOLT.get()) ? 1.0F : 0.0F;
                    });
            ItemProperties.register(ModItems.MULTI_CROSSBOW.get(),
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "grapple"),
                    (stack, level, entity, seed) -> {
                        ChargedProjectiles charged = stack.get(DataComponents.CHARGED_PROJECTILES);
                        return charged != null && charged.contains(ModItems.GRAPPLE_BOLT.get()) ? 1.0F : 0.0F;
                    });
            ItemProperties.register(ModItems.MULTI_CROSSBOW.get(),
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "amethyst"),
                    (stack, level, entity, seed) -> {
                        ChargedProjectiles c = stack.get(DataComponents.CHARGED_PROJECTILES);
                        return c != null && c.contains(net.minecraft.world.item.Items.AMETHYST_SHARD) ? 1.0F : 0.0F;
                    });
            ItemProperties.register(ModItems.MULTI_CROSSBOW.get(),
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "grenades"),
                    // Модель multi_crossbow_amethyst_grenade требует grenades=1,
                    // иначе зачарование «Аметистовые гранаты» никогда не покажет
                    // свой вид заряженного арбалета.
                    (stack, level, entity, seed) ->
                            ModEnchantments.level(stack, ModEnchantments.AMETHYST_GRENADES) > 0 ? 1.0F : 0.0F);
            Item crossbow = ModItems.RAIL_CROSSBOW.get();
            ItemProperties.register(crossbow, ResourceLocation.withDefaultNamespace("pull"),
                (stack, level, entity, seed) -> CrossbowPullWindow.pull(entity, stack));
            ItemProperties.register(crossbow, ResourceLocation.withDefaultNamespace("pulling"),
                (stack, level, entity, seed) -> CrossbowPullWindow.isPulling(entity, stack) ? 1.0F : 0.0F);
            ItemProperties.register(crossbow, ResourceLocation.withDefaultNamespace("charged"),
                (stack, level, entity, seed) -> RailCrossbowItem.isCharged(stack) ? 1.0F : 0.0F);
            ItemProperties.register(crossbow, ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "amethyst"),
                (stack, level, entity, seed) -> RailCrossbowItem.isAmethystLoaded(stack) ? 1.0F : 0.0F);
            ItemProperties.register(crossbow, ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "regenerating"),
                (stack, level, entity, seed) -> RailCrossbowItem.isRegenerating(stack, gameTime(level, entity)) ? 1.0F : 0.0F);
            ItemProperties.register(crossbow, ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "regen"),
                (stack, level, entity, seed) -> { long now = gameTime(level, entity); if (!RailCrossbowItem.isRegenerating(stack, now)) return 0.0F; return 0.01F + RailCrossbowItem.regenProgress(stack, now) * 0.99F; });
            ItemProperties.register(crossbow, ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "condenser"),
                (stack, level, entity, seed) -> ModEnchantments.level(stack, ModEnchantments.AMETHYST_CONDENSER) / 3.0F);
            ItemProperties.register(crossbow, ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "syringe"),
                (stack, level, entity, seed) -> RailCrossbowItem.isSyringeLoaded(stack) ? 1.0F : 0.0F);
            // Есть ли в заряженном шприц-дротике эффект: 0 — пустой дротик
            // (текстура rail_crossbow_syringe_dart_empty), 1 — с жидкостью.
            ItemProperties.register(crossbow, ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "syringe_content"),
                (stack, level, entity, seed) -> RailCrossbowItem.isSyringeLoadedWithContent(stack) ? 1.0F : 0.0F);
            // Уровень заполнения модели: 1.0 — боевой шприц заряжен,
            // 0.75 — шприц-дротик (порог между пустой и полной текстурой
            // в модели syringe_dart, сам эффект переносится целиком).
            ItemProperties.register(ModItems.BATTLE_SYRINGE.get(),
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "fill"),
                    (stack, level, entity, seed) -> SyringeEffects.isCharged(stack) ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.SYRINGE_DART.get(),
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "fill"),
                    (stack, level, entity, seed) -> SyringeEffects.isCharged(stack) ? 0.75F : 0.0F);
            // Заряд малахитовой тапанги: 0–3. Пороги в модели предмета
            // (malachite_tapanga.json) выбирают текстуру стадии во всех трёх
            // рендерах — в руке, в инвентаре и в кобуре.
            ItemProperties.register(ModItems.MALACHITE_TAPANGA.get(),
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "charge"),
                    (stack, level, entity, seed) -> MalachiteTapangaItem.charge(stack));
        });
    }

    private static long gameTime(@Nullable ClientLevel level, @Nullable LivingEntity entity) {
        if (level != null) return level.getGameTime();
        return entity != null ? entity.level().getGameTime() : 0L;
    }

    /**
     * Слой тактической кобуры: добавляется в рендереры всех скинов
     * игроков (обычный и slim) — убранный предмет рисуется на правом бедре.
     */
    @SubscribeEvent
    static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new HolsterRenderLayer(playerRenderer));
                // Малахитовая тапанга в кобуре: своя текстура и физика «как у
                // плаща, но тяжелее» (см. TapangaHolsterLayer).
                playerRenderer.addLayer(new TapangaHolsterLayer(playerRenderer));
                // Надетая кобура — как броня, но на своём удалении от тела.
                playerRenderer.addLayer(new HolsterArmorLayer(playerRenderer, event.getEntityModels()));
                // Броня в призраке накидки: полупрозрачный рендер.
                playerRenderer.addLayer(new StealthGhostArmorLayer(playerRenderer, event.getEntityModels()));
            }
        }
    }

    /**
     * Слои моделей мода: нательная кобура (торс, раздутый на 0.53 px, плюс
     * подсумок) и накидка (торс/капюшон и рукава на 1.03 px — в прилипку к
     * броне с зазором 0.03, торс на 1 px длиннее).
     */
    @SubscribeEvent
    static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HolsterArmorModel.LAYER, HolsterArmorModel::createLayer);
        event.registerLayerDefinition(StealthCloakModel.LAYER, StealthCloakModel::createLayer);
        event.registerLayerDefinition(StealthCloakModel.LAYER_BARE, StealthCloakModel::createBareLayer);
    }

    /** Регистрация рендерера накидки в Curios (обязательная зависимость мода). */
    @SubscribeEvent
    static void onClientSetupCurios(FMLClientSetupEvent event) {
        event.enqueueWork(StealthCloakCuriosRenderer::register);
    }

    /** Кеш содержимого кобур чистится при отключении от сервера. */
    @SubscribeEvent
    static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientHolsterData.clear();
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BOLT.get(), BoltRenderer::new);
        event.registerEntityRenderer(ModEntities.EXPLOSIVE_BOLT.get(), ExplosiveBoltRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAPPLE_BOLT.get(), GrappleBoltRenderer::new);
        event.registerEntityRenderer(ModEntities.AMETHYST_SHARD.get(), AmethystShardRenderer::new);
        event.registerEntityRenderer(ModEntities.AMETHYST_GRENADE.get(), AmethystGrenadeRenderer::new);
        event.registerEntityRenderer(ModEntities.IRON_DART.get(), IronDartRenderer::new);
        event.registerEntityRenderer(ModEntities.AMETHYST_DART.get(), AmethystDartRenderer::new);
        event.registerEntityRenderer(ModEntities.SYRINGE_DART.get(), SyringeDartRenderer::new);
    }

    @SubscribeEvent
    static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.DASH_TRAIL.get(), sprites -> new DashTrailParticle.Provider(sprites));
        // Три вида аметистовой пыли, у каждого свой JSON и своя анимация.
        event.registerSpriteSet(ModParticles.MALACHITE_GLINT.get(),
                sprites -> new AmethystDustParticle.Provider(sprites, AmethystDustParticle.Variant.GLINT));
        event.registerSpriteSet(ModParticles.AMETHYST_DUST_GLINT.get(),
                sprites -> new AmethystDustParticle.Provider(sprites, AmethystDustParticle.Variant.GLINT));
        event.registerSpriteSet(ModParticles.AMETHYST_DUST_SHIMMER.get(),
                sprites -> new AmethystDustParticle.Provider(sprites, AmethystDustParticle.Variant.SHIMMER));
        event.registerSpriteSet(ModParticles.AMETHYST_DUST_SPARK.get(),
                sprites -> new AmethystDustParticle.Provider(sprites, AmethystDustParticle.Variant.SPARK));
    }

    @SubscribeEvent
    static void onRegisterItemDecorations(RegisterItemDecorationsEvent event) {
        event.register(ModItems.MULTI_CROSSBOW.get(), new MagazineBarDecorator());
        event.register(ModItems.MALACHITE_TAPANGA.get(), (graphics, font, stack, x, y) ->
                SlotChargeBar.draw(graphics, x, y, stack.isBarVisible(), MalachiteTapangaItem.charge(stack),
                        MalachiteTapangaItem.MAX_CHARGE, 0xFF40E0D0));
    }

    @SubscribeEvent
    static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new MultiCrossbowClientExtensions(), ModItems.MULTI_CROSSBOW.get());
        event.registerItem(new RailCrossbowClientExtensions(), ModItems.RAIL_CROSSBOW.get());
        // Арбалетная поза рук: укол (charge) и заряженный предмет (hold).
        event.registerItem(new SyringeClientExtensions(),
                ModItems.BATTLE_SYRINGE.get(), ModItems.SYRINGE_DART.get());
        // Зелье во второй руке при заливке в шприц — статичная поза «у рта».
        // Ванильные зелья своих расширений не имеют, поэтому регистрация
        // не конфликтует; обычное питьё обрабатывается как раньше.
        event.registerItem(new PotionClientExtensions(),
                Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);
    }

    /**
     * Тонировка слоя жидкости.
     *
     * <p>В моделях шприца/дротика {@code layer0} — жидкость (tintindex 0),
     * {@code layer1} — корпус (tintindex 1). Цвет берётся из
     * {@code potion_contents}: усреднение цветов эффектов с весом
     * «уровень + 1», ровно как у ванильного зелья. Для остальных слоёв
     * возвращается -1 (без тонировки).
     */
    @SubscribeEvent
    static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? SyringeEffects.color(stack) : -1,
                ModItems.BATTLE_SYRINGE.get(), ModItems.SYRINGE_DART.get());
        event.register((stack, tintIndex) -> tintIndex == 0
                        ? RailCrossbowItem.syringeColor(stack) : -1,
                ModItems.RAIL_CROSSBOW.get());
    }

    private ClientSetup() {}
}
