package com.example.hell_yeah_stuff.registry;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.item.AmethystDartItem;
import com.example.hell_yeah_stuff.item.BattleSyringeItem;
import com.example.hell_yeah_stuff.item.BeltSlotCurioItem;
import com.example.hell_yeah_stuff.item.BoltItem;
import com.example.hell_yeah_stuff.item.ExplosiveBoltItem;
import com.example.hell_yeah_stuff.item.GrappleBoltItem;
import com.example.hell_yeah_stuff.item.IronDartItem;
import com.example.hell_yeah_stuff.item.MalachiteTapangaItem;
import com.example.hell_yeah_stuff.item.MultiCrossbowItem;
import com.example.hell_yeah_stuff.item.RailCrossbowItem;
import com.example.hell_yeah_stuff.item.SyringeDartItem;
import com.example.hell_yeah_stuff.item.TacticalHolsterItem;
import com.example.hell_yeah_stuff.item.StealthCloakItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HellYeahStuffMod.MODID);

    public static final DeferredItem<Item> MULTI_CROSSBOW = ITEMS.register("multi_crossbow",
            () -> new MultiCrossbowItem(new Item.Properties().stacksTo(1).durability(326)));

    /**
     * Рельсовый арбалет. Прочность как у ванильного арбалета (465).
     */
    public static final DeferredItem<Item> RAIL_CROSSBOW = ITEMS.register("rail_crossbow",
            () -> new RailCrossbowItem(new Item.Properties().stacksTo(1).durability(465)));

    /** Обычный болт — боеприпас мульти-арбалета, расходник без прочности, стак 64. */
    public static final DeferredItem<Item> BOLT = ITEMS.register("bolt",
            () -> new BoltItem(new Item.Properties()));

    public static final DeferredItem<Item> EXPLOSIVE_BOLT = ITEMS.register("explosive_bolt",
            () -> new ExplosiveBoltItem(new Item.Properties()));

    /** Цепкий болт (крюк-кошка) — расходник без прочности. */
    public static final DeferredItem<Item> GRAPPLE_BOLT = ITEMS.register("grapple_bolt",
            () -> new GrappleBoltItem(new Item.Properties()));

    /** Железный дротик — боеприпас рельсового арбалета, стак 64. */
    public static final DeferredItem<Item> IRON_DART = ITEMS.register("iron_dart",
            () -> new IronDartItem(new Item.Properties()));

    /**
     * Аметистовый дротик — боеприпас рельсового арбалета. Скрафтить нельзя:
     * его синтезирует зачарование «Аметистовый конденсатор» или продаёт
     * лучник-мастер (см. ModTrades).
     */
    public static final DeferredItem<Item> AMETHYST_DART = ITEMS.register("amethyst_dart",
            () -> new AmethystDartItem(new Item.Properties()));

    /**
     * Шприц-дротик — боеприпас рельсового арбалета с эффектом внутри.
     * Заряжается уколом в себя (ПКМ), забирает эффект игрока целиком
     * (см. {@code SyringeEffects#DART_TRANSFER}).
     */
    public static final DeferredItem<Item> SYRINGE_DART = ITEMS.register("syringe_dart",
            () -> new SyringeDartItem(new Item.Properties()));

    /**
     * Боевой шприц — меч на 325 использований: урон 5, скорость атаки 1.7.
     * ПКМ забирает эффект владельца, удар передаёт его цели.
     */
    public static final DeferredItem<Item> BATTLE_SYRINGE = ITEMS.register("battle_syringe",
            () -> new BattleSyringeItem(BattleSyringeItem.createProperties()));

    /**
     * Малахитовая тапанга — топор на 1312 использований: урон 6, скорость атаки 1.6.
     * Каждый удар добавляет заряд (0–3); на третьем удар лечит владельца на
     * 4 единицы и бьёт на 4 сильнее (см. {@link MalachiteTapangaItem}).
     * Рубит дерево как обычный топор. Выпадает из разбойников с топором.
     */
    public static final DeferredItem<Item> MALACHITE_TAPANGA = ITEMS.register("malachite_tapanga",
            () -> new MalachiteTapangaItem(MalachiteTapangaItem.createProperties()));


    // Блочный магазин — Curios-аксессуар слота «belt»: мульти-арбалет дозаряжается сам.
    public static final DeferredItem<Item> BLOCK_MAGAZINE = ITEMS.register("block_magazine",
            () -> new BeltSlotCurioItem(new Item.Properties().stacksTo(1),
                    "tooltip.hell_yeah_stuff.block_magazine"));

    // Тактическая кобура — Curios-аксессуар слота «belt»: хранит один инструмент/оружие (бинд V).
    // Постоянной строки тултипа нет: всё, что нужно, показывает SHIFT-подсказка
    // (см. ItemTooltipHandler -> tooltip.hell_yeah_stuff.detail.tactical_holster).
    public static final DeferredItem<Item> TACTICAL_HOLSTER = ITEMS.register("tactical_holster",
            () -> new TacticalHolsterItem(new Item.Properties().stacksTo(1)));

    /**
     * Материал скрытной накидки: защиты нет (это плащ, не броня),
     * текстура слоя — {@code textures/models/armor/stealth_cloak_layer_1.png}.
     */
    public static final ArmorMaterial STEALTH_CLOAK_MATERIAL = new ArmorMaterial(
            Map.of(),
            0,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.EMPTY,
            List.of(new ArmorMaterial.Layer(
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "stealth_cloak"))),
            0.0F,
            0.0F);

    // Магическая роба — Curios-аксессуар слота «back»: зажатый Shift делает
    // владельца невидимым для остальных и сбрасывает цель мобов.
    public static final DeferredItem<Item> STEALTH_CLOAK = ITEMS.register("stealth_cloak",
            () -> new StealthCloakItem(new Item.Properties().stacksTo(1)));

    // ------------------------------------------------------------------
    // Ингредиенты для крафта арбалетов, болтов и дротиков
    // ------------------------------------------------------------------

    /** Тетива — ингредиент, обычный стак 64. */
    public static final DeferredItem<Item> BOWSTRING = ITEMS.register("bowstring",
            () -> new Item(new Item.Properties()));

    /** Колодка арбалета — ингредиент, обычный стак 64. */
    public static final DeferredItem<Item> CROSSBOW_BLOCK = ITEMS.register("crossbow_block",
            () -> new Item(new Item.Properties()));

}
