package com.example.hell_yeah_stuff.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;

/** Одна цветная плашка на заряд, с пикселем тени справа и снизу. */
final class SlotChargeBar {
    private static final int WIDTH = 14;
    private static final int SHADOW = 0xFF000000;

    private SlotChargeBar() {}

    static boolean draw(GuiGraphics graphics, int slotX, int slotY, boolean durabilityVisible,
                        int charge, int capacity, int color) {
        if (charge <= 0) {
            return false;
        }
        int x = slotX + 2;
        int y = slotY + (durabilityVisible ? 10 : 13);
        // Каждая ячейка включает правую тень. Остаток ширины отдаём первым ячейкам.
        int cellWidth = WIDTH / capacity;
        int extraPixels = WIDTH % capacity;
        // Высота счётчика стака (+200), перед GUI-моделью предмета (+150).
        int z = 200;
        RenderType layer = RenderType.gui();
        graphics.fill(layer, x, y, x + WIDTH, y + 2, z, SHADOW);
        int left = x;
        for (int i = 0; i < Math.min(charge, capacity); i++) {
            int right = left + cellWidth + (i < extraPixels ? 1 : 0);
            graphics.fill(layer, left, y, right - 1, y + 1, z, color);
            left = right;
        }
        return true;
    }
}
