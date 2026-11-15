package com.example.hell_yeah_stuff.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Скрытная накидка — аксессуар слота Curios «body» (туловище).
 * Надевается и отображается только из слота Curios (не броня).
 *
 * <p>Механика скрытности — клиентская (см.
 * {@link com.example.hell_yeah_stuff.client.StealthCloakHandler}); рендер на
 * спине поверх брони — {@link com.example.hell_yeah_stuff.client.StealthCloakCuriosRenderer}.
 *
 * <p>Подсказка по SHIFT добавляется клиентским
 * {@link com.example.hell_yeah_stuff.client.ItemTooltipHandler}, как у остальных
 * предметов мода.
 */
public class StealthCloakItem extends Item {

    public StealthCloakItem(Properties properties) {
        super(properties);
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
}
