package com.example.hell_yeah_stuff.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Частица эффекта «Аметистовая пыль» — фиолетовая пылинка, поднимающаяся от
 * блока, который прошла цель.
 *
 * <p>Своя частица нужна, чтобы эффект не рисовал ванильные «спиральки»:
 * {@code visible = false} ставит дротик, а для остальных источников эффекта
 * их гасит {@code AmethystDustParticleHandler}. Единственная визуализация —
 * эти пылинки, по вспышке на каждый пройденный блок.
 *
 * <p>Видов пыли три, и все — с покадровой анимацией ({@link Variant}):
 * гранёный блик, мягкое мерцание и крошечная искра. Вариант выбирает сервер
 * на каждую вспышку ({@code ModParticles#randomAmethystDust}), поэтому в одной
 * вспышке вид всегда один, а соседние вспышки отличаются — пыль не превращается
 * в кашу из трёх спрайтов в одной точке.
 *
 * <p>Рендер обычный, как у {@link DashTrailParticle}: квад всегда развёрнут к
 * камере, спрайты лежат в {@code textures/particle/amethyst_dust/}. Число кадров
 * задаёт JSON частицы, а не код: {@link #setSpriteFromAge} раскладывает их по
 * времени жизни сам. Время жизни подобрано так, чтобы кадр держался примерно
 * 1.5–4 тика: медленнее — и пыль «застывает», быстрее — и анимация сливается.
 */
public class AmethystDustParticle extends TextureSheetParticle {

    /**
     * Вид пыли: набор кадров (задаётся JSON-ом типа) и характер движения.
     *
     * <p>Параметры подобраны под конкретные спрайты: «блик» — 5 кадров
     * 1→5→9→8→4 непрозрачных пикселя (вспыхивает и гаснет), «мерцание» —
     * 3 кадра мягкого пятна 9→8→4, «искра» — 5 кадров точки 11→8→4→2→1.
     */
    public enum Variant {

        /** Гранёный блик: вспыхивает, растёт и гаснет, поднимаясь неспешно. */
        GLINT(new Look(0.115F, 0.035F, 10, 4, 0.035D, 0.05D, 0.97F, 1.0F, 0.97F, 1.0F)),

        /** Мягкое мерцание: крупное круглое пятно, почти не двигается в стороны. */
        SHIMMER(new Look(0.140F, 0.050F, 9, 3, 0.020D, 0.04D, 0.98F, 1.0F, 1.0F, 1.0F)),

        /** Крошечная искра: мелкая, разлетается от ног и быстро сходит на нет. */
        SPARK(new Look(0.075F, 0.020F, 7, 3, 0.045D, 0.09D, 0.93F, 0.86F, 0.62F, 1.0F));

        private final Look look;

        Variant(Look look) {
            this.look = look;
        }

        /**
         * Настройки вида.
         *
         * @param size       базовый размер квада (рисуется {@code 2 * size} блоков)
         * @param sizeJitter случайная добавка к размеру, чтобы пылинки не были близнецами
         * @param life       базовое время жизни в тиках
         * @param lifeJitter случайная добавка к времени жизни
         * @param rise       вертикальная скорость: пыль всплывает
         * @param spread     разброс горизонтальной скорости
         * @param shrink     множитель размера за тик: пылинка слегка оседает
         * @param tintR      красный канал тонировки спрайта
         * @param tintG      зелёный канал тонировки спрайта
         * @param tintB      синий канал тонировки спрайта
         */
        private record Look(float size, float sizeJitter, int life, int lifeJitter,
                            double rise, double spread, float shrink,
                            float tintR, float tintG, float tintB) {}
    }

    private final SpriteSet sprites;
    private final Variant variant;

    protected AmethystDustParticle(ClientLevel level, double x, double y, double z,
                                   SpriteSet sprites, Variant variant) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.variant = variant;
        Variant.Look look = variant.look;
        this.lifetime = look.life() + this.random.nextInt(look.lifeJitter() + 1);
        this.gravity = 0.0F;
        this.friction = 0.90F;
        this.hasPhysics = false;
        this.quadSize = look.size() + this.random.nextFloat() * look.sizeJitter();
        // Пыль всплывает и расходится в стороны; искра разлетается заметнее.
        this.xd = (this.random.nextDouble() - 0.5D) * look.spread();
        this.yd = look.rise() * (0.7D + this.random.nextDouble() * 0.6D);
        this.zd = (this.random.nextDouble() - 0.5D) * look.spread();
        // Спрайты уже окрашены в аметист, поэтому тонировка лишь подправляет
        // оттенок: «искра» белая и её надо подкрасить, остальные — почти белым.
        this.setColor(look.tintR(), look.tintG(), look.tintB());
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            this.setSpriteFromAge(this.sprites);
            // Растворяется к концу жизни и слегка оседает в размере.
            this.alpha = 1.0F - (float) this.age / this.lifetime;
            this.quadSize *= this.variant.look.shrink();
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Провайдер одного вида: у каждого типа частицы свой набор кадров. */
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final Variant variant;

        public Provider(SpriteSet sprites, Variant variant) {
            this.sprites = sprites;
            this.variant = variant;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new AmethystDustParticle(level, x, y, z, this.sprites, this.variant);
        }
    }
}
