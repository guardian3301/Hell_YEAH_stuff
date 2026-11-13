package com.example.hell_yeah_stuff.registry;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.effect.BleedingEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Эффекты, используемые оставшимся контентом мода. */
public final class ModMobEffects {

    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, HellYeahStuffMod.MODID);

    /** Метка от взрывного дротика; её истечение обрабатывает ExplosivenessHandler. */
    public static final DeferredHolder<MobEffect, MobEffect> EXPLOSIVENESS =
            MOB_EFFECTS.register("explosiveness",
                    () -> new MobEffect(MobEffectCategory.HARMFUL, 0xFF6A00) {});

    /**
     * Кровотечение (от ножа с бэкстебом, зачарование «Кровотечение»):
     * 1 урон в секунду. Урон магический — броня его не режет, вспышки урона
     * не блокируются неуязвимостью из-за {@code applyEffectTick} в тик
     * кратный 20.
     */
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING =
            MOB_EFFECTS.register("bleeding", BleedingEffect::new);

    private ModMobEffects() {}
}
