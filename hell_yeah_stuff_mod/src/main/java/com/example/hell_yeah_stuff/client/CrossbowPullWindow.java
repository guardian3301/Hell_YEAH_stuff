package com.example.hell_yeah_stuff.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

/**
 * Окно анимации «натягивания» для арбалетов мода.
 *
 * <p><b>Почему это нужно.</b> Ванильный арбалет заряжается не в момент полного
 * натяжения, а в момент ОТПУСКАНИЯ ПКМ: {@code CrossbowItem#useOnRelease}
 * возвращает {@code true}, поэтому {@code LivingEntity#updateUsingItem} не
 * завершает использование, когда {@code useItemRemaining} доходит до нуля.
 * Состояние {@code isUsingItem()} остаётся {@code true} всё время, пока кнопка
 * зажата — и {@code useItemRemaining} продолжает уходить в минус.
 *
 * <p>Из-за этого всё, что привязано к {@code isUsingItem()}, висело
 * бесконечно: поза рук {@code CROSSBOW_CHARGE} и кадр модели {@code pulling_2}
 * не возвращались в спокойное состояние даже когда тетива давно натянута.
 *
 * <p>Поэтому анимация ограничена окном: полное натяжение плюс
 * {@link #HOLD_TICKS} тиков «дотягивания». Дальше руки и модель возвращаются
 * в обычное положение, хотя предмет формально всё ещё используется.
 */
public final class CrossbowPullWindow {

    /**
     * Сколько тиков анимация живёт ПОСЛЕ полного натяжения.
     * 20 тиков = 1 секунда.
     */
    public static final int HOLD_TICKS = 20;

    private CrossbowPullWindow() {
    }

    /**
     * Натяжение уже завершено, но игрок всё ещё держит ПКМ.
     * В этом состоянии анимацию показывать не нужно.
     */
    public static boolean isFinished(LivingEntity entity, ItemStack stack) {
        if (entity == null || stack == null || stack.isEmpty()) {
            return true;
        }
        return entity.getTicksUsingItem()
                > CrossbowItem.getChargeDuration(stack, entity) + HOLD_TICKS;
    }

    /**
     * Предмет сейчас в руке и находится в пределах окна натяжения.
     * Именно этот признак должен питать предикат модели {@code pulling}
     * и позу {@code CROSSBOW_CHARGE}.
     */
    public static boolean isPulling(LivingEntity entity, ItemStack stack) {
        if (entity == null || stack == null || stack.isEmpty()) {
            return false;
        }
        if (!entity.isUsingItem() || entity.getUseItem() != stack) {
            return false;
        }
        // Заряженный арбалет показывает кадр «заряжен», а не «натягивается».
        if (CrossbowItem.isCharged(stack)) {
            return false;
        }
        return !isFinished(entity, stack);
    }

    /**
     * Прогресс натяжения 0..1 для предиката {@code pull}.
     * Вне окна натяжения — 0, чтобы модель не оставалась на последнем кадре.
     */
    public static float pull(LivingEntity entity, ItemStack stack) {
        if (!isPulling(entity, stack)) {
            return 0.0F;
        }
        int charge = Math.max(1, CrossbowItem.getChargeDuration(stack, entity));
        return Math.min(1.0F, (float) entity.getTicksUsingItem() / (float) charge);
    }
}
