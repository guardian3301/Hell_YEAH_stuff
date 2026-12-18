package com.example.hell_yeah_stuff.registry;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Ключи оставшихся data-driven зачарований и утилиты чтения их уровней. */
public final class ModEnchantments {

    public static final ResourceKey<Enchantment> AMETHYST_GRENADES = key("amethyst_grenades");
    public static final ResourceKey<Enchantment> DASH = key("dash");
    public static final ResourceKey<Enchantment> AMETHYST_CONDENSER = key("amethyst_condenser");
    public static final ResourceKey<Enchantment> SOUL_BOUND = key("soul_bound");
    public static final ResourceKey<Enchantment> PHANTOM_STRIKE = key("phantom_strike");
    public static final ResourceKey<Enchantment> SNEAKY_STRIKE = key("sneaky_strike");
    public static final ResourceKey<Enchantment> SPRING = key("spring");
    public static final ResourceKey<Enchantment> STRONG_LEGS = key("strong_legs");
    public static final ResourceKey<Enchantment> BARBED_STEEL = key("barbed_steel");
    public static final ResourceKey<Enchantment> STERILE_MEASURES = key("sterile_measures");

    public static int level(ItemStack stack, Holder<Enchantment> enchantment) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
    }

    public static int level(ItemStack stack, ResourceKey<Enchantment> key) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            if (entry.getKey().is(key)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT,
                ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, path));
    }

    private ModEnchantments() {}
}

