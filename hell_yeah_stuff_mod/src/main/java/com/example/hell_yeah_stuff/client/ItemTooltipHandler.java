package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.registry.ModEnchantments;
import com.example.hell_yeah_stuff.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Подробные подсказки по SHIFT для предметов и зачарований мода.
 *
 * <p>Событие клиентское: строки биндов берутся из живых {@link net.minecraft.client.KeyMapping}
 * ({@link ModKeyMappings#HOLSTER_KEY}, {@link ModKeyMappings#DASH_KEY}), поэтому
 * в подсказке всегда видно то, на что действие назначено СЕЙЧАС, а не дефолтную клавишу.
 *
 * <p>Описания зачарований добавляются только к предметам, которые их реально несут
 * ({@link ModEnchantments#level} читает и обычные чары, и {@code stored_enchantments}
 * зачарованных книг), поэтому книга с «Рывком» тоже расскажет про бинд.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID, value = Dist.CLIENT)
public final class ItemTooltipHandler {

    /** Префикс ключей подробных описаний. */
    private static final String DETAIL = "tooltip.hell_yeah_stuff.detail.";

    @SubscribeEvent
    static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> details = new ArrayList<>();
        appendItemDetails(stack, details);
        appendEnchantmentDetails(stack, details);
        ShiftTooltip.apply(event.getToolTip(), details);
    }

    /** Подробности самих предметов: что принимают в амуницию и что делают по клавишам. */
    private static void appendItemDetails(ItemStack stack, List<Component> details) {
        if (stack.is(ModItems.RAIL_CROSSBOW.get())) {
            details.add(ShiftTooltip.detail(DETAIL + "rail_crossbow"));
        }
        if (stack.is(ModItems.MULTI_CROSSBOW.get())) {
            details.add(ShiftTooltip.detail(DETAIL + "multi_crossbow"));
        }
        if (stack.is(ModItems.TACTICAL_HOLSTER.get())) {
            // Бинд динамический: показывает текущее назначение клавиши кобуры.
            details.add(ShiftTooltip.detail(DETAIL + "tactical_holster",
                    ModKeyMappings.HOLSTER_KEY.getTranslatedKeyMessage()));
        }
        if (stack.is(ModItems.BATTLE_SYRINGE.get())) {
            details.add(ShiftTooltip.detail(DETAIL + "battle_syringe.use"));
            details.add(ShiftTooltip.detail(DETAIL + "battle_syringe.inject"));
            details.add(ShiftTooltip.detail(DETAIL + "battle_syringe.attack"));
        }
        if (stack.is(ModItems.SYRINGE_DART.get())) {
            details.add(ShiftTooltip.detail(DETAIL + "syringe_dart"));
        }
        if (stack.is(ModItems.AMETHYST_DART.get())) {
            details.add(ShiftTooltip.detail(DETAIL + "amethyst_dart"));
        }
        if (stack.is(ModItems.STEALTH_CLOAK.get())) {
            details.add(ShiftTooltip.detail(DETAIL + "stealth_cloak"));
        }
        if (stack.is(ModItems.MALACHITE_TAPANGA.get())) {
            details.add(ShiftTooltip.detail(DETAIL + "malachite_tapanga"));
        }
    }

    /** Подробности зачарований мода — только у предметов, на которых они есть. */
    private static void appendEnchantmentDetails(ItemStack stack, List<Component> details) {
        if (ModEnchantments.level(stack, ModEnchantments.STERILE_MEASURES) > 0) {
            details.add(ShiftTooltip.detail(DETAIL + "sterile_measures"));
        }
        if (ModEnchantments.level(stack, ModEnchantments.AMETHYST_CONDENSER) > 0) {
            details.add(ShiftTooltip.detail(DETAIL + "amethyst_condenser"));
        }
        if (ModEnchantments.level(stack, ModEnchantments.AMETHYST_GRENADES) > 0) {
            details.add(ShiftTooltip.detail(DETAIL + "amethyst_grenades"));
        }
        if (ModEnchantments.level(stack, ModEnchantments.DASH) > 0) {
            // Бинд динамический: показывает текущее назначение клавиши рывка.
            details.add(ShiftTooltip.detail(DETAIL + "dash",
                    ModKeyMappings.DASH_KEY.getTranslatedKeyMessage()));
        }
        if (ModEnchantments.level(stack, ModEnchantments.PHANTOM_STRIKE) > 0) {
            details.add(ShiftTooltip.detail(DETAIL + "phantom_strike",
                    ModKeyMappings.PHANTOM_STRIKE_KEY.getTranslatedKeyMessage()));
        }
        if (ModEnchantments.level(stack, ModEnchantments.SNEAKY_STRIKE) > 0) {
            details.add(ShiftTooltip.detail(DETAIL + "sneaky_strike"));
        }
        if (ModEnchantments.level(stack, ModEnchantments.SOUL_BOUND) > 0) {
            details.add(ShiftTooltip.detail(DETAIL + "soul_bound"));
        }
    }

    private ItemTooltipHandler() {}
}
