package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.item.MultiCrossbowItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.client.IItemDecorator;

/**
 * Жёлтая шкала магазина: полная для двух выстрелов, половина для одного.
 * Пустая скрыта. Занимает место шкалы прочности или рисуется выше, если та видна.
 */
public final class MagazineBarDecorator implements IItemDecorator {

    private static final int YELLOW = 0xFFFFD830;

    @Override
    public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return false;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.getBoolean(MultiCrossbowItem.TAG_MAG)) {
            return false;
        }
        int charges = tag.getInt(MultiCrossbowItem.TAG_CHARGES);
        return SlotChargeBar.draw(guiGraphics, xOffset, yOffset, stack.isBarVisible(), charges, 2, YELLOW);
    }
}
