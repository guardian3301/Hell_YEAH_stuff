package com.example.hell_yeah_stuff.registry;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.effect.AmethystDustEffect;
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

    /** Метка от взрывного болта; её истечение обрабатывает ExplosivenessHandler. */
    public static final DeferredHolder<MobEffect, MobEffect> EXPLOSIVENESS =
            MOB_EFFECTS.register("explosiveness",
                    () -> new MobEffect(MobEffectCategory.HARMFUL, 0xFF6A00) {});

    /**
     * Кровотечение (удар в спину топором, зачарование «Подлый удар»):
     * 1 урон в секунду. Урон магический — броня его не режет, а тик эффекта
     * приходится на кратные 20 тики.
     */
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING =
            MOB_EFFECTS.register("bleeding", BleedingEffect::new);

    /**
     * Аметистовая пыль (попадание аметистового дротика): уровень I–III,
     * 5/7/9 секунд. Каждый пройденный по земле блок с шансом 25 % снимает
     * 0.5 сердца (в среднем 0.25 HP за блок), но кожаные ботинки защищают
     * от урона целиком; пыль при этом продолжает осыпаться
     * (см. {@link AmethystDustEffect}).
     */
    public static final DeferredHolder<MobEffect, MobEffect> AMETHYST_DUST =
            MOB_EFFECTS.register("amethyst_dust", AmethystDustEffect::new);

    private ModMobEffects() {}
}
