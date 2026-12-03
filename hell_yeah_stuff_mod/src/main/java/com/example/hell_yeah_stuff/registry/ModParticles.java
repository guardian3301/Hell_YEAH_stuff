package com.example.hell_yeah_stuff.registry;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** Кастомные частицы мода. */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, HellYeahStuffMod.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MALACHITE_GLINT =
            PARTICLE_TYPES.register("malachite_glint", () -> new SimpleParticleType(false));

    /** След рывка при отцеплении крюка-кошки (particle/dash_trail). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DASH_TRAIL =
            PARTICLE_TYPES.register("dash_trail", () -> new SimpleParticleType(false));

    /**
     * Аметистовая пыль, вариант «блик»: гранёная фиолетовая искра
     * (particle/amethyst_dust_glint, 5 кадров анимации).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> AMETHYST_DUST_GLINT =
            PARTICLE_TYPES.register("amethyst_dust_glint", () -> new SimpleParticleType(false));

    /**
     * Аметистовая пыль, вариант «мерцание»: мягкое круглое пятнышко, которое
     * разгорается и гаснет (particle/amethyst_dust_shimmer, 3 кадра).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> AMETHYST_DUST_SHIMMER =
            PARTICLE_TYPES.register("amethyst_dust_shimmer", () -> new SimpleParticleType(false));

    /**
     * Аметистовая пыль, вариант «искра»: крошечная точка, разлетающаяся от
     * ног (particle/amethyst_dust_spark, 5 кадров).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> AMETHYST_DUST_SPARK =
            PARTICLE_TYPES.register("amethyst_dust_spark", () -> new SimpleParticleType(false));

    /**
     * Все варианты пыли: на каждую вспышку сервер выбирает один из них, поэтому
     * в одной вспышке вид всегда один, а соседние вспышки — разные. Так пыль не
     * превращается в «кашу» из трёх спрайтов в одной точке.
     */
    private static final List<DeferredHolder<ParticleType<?>, SimpleParticleType>> AMETHYST_DUST_VARIANTS =
            List.of(AMETHYST_DUST_GLINT, AMETHYST_DUST_SHIMMER, AMETHYST_DUST_SPARK);

    /**
     * Случайный вариант аметистовой пыли для одной вспышки.
     *
     * <p>{@link RandomSource} передаётся снаружи (обычно {@code entity.getRandom()}),
     * чтобы выбор шёл из общего сида мира и совпадал на сервере и клиенте.
     */
    public static SimpleParticleType randomAmethystDust(RandomSource random) {
        return AMETHYST_DUST_VARIANTS.get(random.nextInt(AMETHYST_DUST_VARIANTS.size())).get();
    }

    private ModParticles() {}
}
