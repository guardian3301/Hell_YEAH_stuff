package com.example.hell_yeah_stuff.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Аксессуар, который надевается только в Curios-слот ремня
 * (см. data/curios/tags/item/belt.json). В тултипе подсказывает слот.
 */
public class BeltSlotCurioItem extends Item {

    /** Ключ постоянной строки тултипа; {@code null} — строка не добавляется. */
    private final String tooltipKey;

    public BeltSlotCurioItem(Properties properties, String tooltipKey) {
        super(properties);
        this.tooltipKey = tooltipKey;
    }

    /** Аксессуар без постоянной строки тултипа (подсказки даёт SHIFT-обработчик). */
    public BeltSlotCurioItem(Properties properties) {
        this(properties, null);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (this.tooltipKey != null) {
            tooltip.add(Component.translatable(this.tooltipKey).withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
