package com.example.hell_yeah_stuff.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Скрытная накидка — Curios-аксессуар слота «back» (спина, тег
 * {@code curios:back}). Надевается и отображается только из слота Curios
 * (не броня), поэтому брони не даёт.
 *
 * <p>Зажатый Shift при надетой накидке включает скрытность: остальные игроки
 * перестают видеть владельца, а мобы сбрасывают цель и не берут его в цель
 * с дистанции больше 0.75 блока (см.
 * {@link com.example.hell_yeah_stuff.event.StealthCloakServerHandler}).
 * Клиентская часть — {@link com.example.hell_yeah_stuff.client.StealthCloakHandler};
 * рендер на спине поверх брони — {@link com.example.hell_yeah_stuff.client.StealthCloakCuriosRenderer}.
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
