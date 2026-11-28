package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.effect.AmethystDustEffect;
import com.example.hell_yeah_stuff.registry.ModMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.EffectParticleModificationEvent;

/**
 * Гасит ванильные «спиральки» эффекта «Аметистовая пыль».
 *
 * <p>Сам эффект частиц не спавнит: единственная визуализация — собственные
 * частицы {@code hell_yeah_stuff:amethyst_dust_glint/_shimmer/_spark},
 * которые {@link AmethystDustEffect} выдаёт на каждый пройденный блок. Но
 * ванильный {@code LivingEntity} постоянно подмешивает к цели частицы всех
 * активных эффектов — это и была «базовая» спиралька, висевшая вместе с пылью.
 *
 * <p>Дротик накладывает эффект с {@code visible = false}, однако команда
 * {@code /effect give}, зелья и чужие моды создают инстанс с
 * {@code visible = true}, и спиральки возвращаются. Событие приходит на каждый
 * эффект цели при пересборке списка частиц (сервер), поэтому здесь видимость
 * гасится независимо от источника. Иконка эффекта не страдает: она управляется
 * отдельным флагом {@code showIcon}.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class AmethystDustParticleHandler {

    @SubscribeEvent
    static void onEffectParticles(EffectParticleModificationEvent event) {
        MobEffectInstance instance = event.getEffect();
        if (instance.getEffect().value() != ModMobEffects.AMETHYST_DUST.get()) {
            return;
        }
        event.setVisible(false);
    }

    private AmethystDustParticleHandler() {}
}
