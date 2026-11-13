package com.example.hell_yeah_stuff.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Скрытная накидка — аксессуар слота Curios «body» (туловище).
 * Надевается и отображается только из слота Curios (не броня).
 *
 * <p>Механика скрытности — клиентская (см.
 * {@link com.example.hell_yeah_stuff.client.StealthCloakHandler}); рендер на
 * спине поверх брони — {@link com.example.hell_yeah_stuff.client.StealthCloakCuriosRenderer}.
 */
public class StealthCloakItem extends Item {

    private final String tooltipKey;

    public StealthCloakItem(Properties properties, String tooltipKey) {
        super(properties);
        this.tooltipKey = tooltipKey;
    }

    /** Накидка зачаровывается в столе и наковальней (см. TacticalHolsterItem). */
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 9;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.tooltipKey).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
