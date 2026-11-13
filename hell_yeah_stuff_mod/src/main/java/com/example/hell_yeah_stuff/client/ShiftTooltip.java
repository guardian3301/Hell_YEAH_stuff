package com.example.hell_yeah_stuff.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * «Раскрываемая» часть подсказки предмета.
 *
 * <p>Свёрнутый вид — одна серая строка
 * «Нажмите SHIFT для подробного описания» ({@link ChatFormatting#GRAY}, §7).
 * Развёрнутый (SHIFT зажат) — строки подробностей зелёным
 * ({@link ChatFormatting#GREEN}, §a).
 *
 * <p>Строки подробностей собираются заранее: их наличие решает, показывать ли
 * серую подсказку вообще. Предмет без единой подробности остаётся с обычной
 * подсказкой, без «пустого» приглашения нажать SHIFT.
 */
public final class ShiftTooltip {

    /** Ключ серой строки-приглашения. */
    public static final String HINT_KEY = "tooltip.hell_yeah_stuff.shift_hint";

    /**
     * Зажат ли SHIFT (подробности раскрыты).
     *
     * <p>{@link Screen#hasShiftDown()} читает состояние клавиш через окно игры,
     * а подсказки собираются и во время старта (создание поискового дерева
     * креатива), когда окна может ещё не быть. Поэтому проверка защищена:
     * без окна считаем, что SHIFT не зажат, — подсказка просто останется
     * свёрнутой вместо падения.
     */
    public static boolean isExpanded() {
        try {
            return Screen.hasShiftDown();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Зелёная строка подробностей; {@code args} — подстановки (например, бинд). */
    public static Component detail(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.GREEN);
    }

    /**
     * Дописывает блок в конец подсказки: развёрнуто — сами строки,
     * свёрнуто — серое приглашение. Пустой список ничего не добавляет.
     */
    public static void apply(List<Component> tooltip, List<Component> details) {
        if (details.isEmpty()) {
            return;
        }
        if (isExpanded()) {
            tooltip.addAll(details);
        } else {
            tooltip.add(Component.translatable(HINT_KEY).withStyle(ChatFormatting.GRAY));
        }
    }

    private ShiftTooltip() {}
}
