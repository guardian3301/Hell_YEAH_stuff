package com.example.hell_yeah_stuff.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Кровотечение: 1 урон в секунду (магический — броня не режет),
 * накладывается бэкстебом ножа с зачарованием «Кровотечение».
 * Длительность задаётся уровнем зачарования (3/5/7 секунд),
 * урон наносится на каждом кратном 20 тике.
 */
public class BleedingEffect extends MobEffect {

    /** Урон раз в секунду: тик срабатывает на кратных 20 тиках. */
    private static final int TICK_INTERVAL = 20;

    public BleedingEffect() {
        super(MobEffectCategory.HARMFUL, 0x8B0000);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % TICK_INTERVAL == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity living, int amplifier) {
        living.hurt(living.damageSources().magic(), 1.0F);
        return true;
    }
}
