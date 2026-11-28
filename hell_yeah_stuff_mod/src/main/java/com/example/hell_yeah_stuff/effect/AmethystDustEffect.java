package com.example.hell_yeah_stuff.effect;

import com.example.hell_yeah_stuff.registry.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * «Аметистовая пыль» — след аметистового дротика.
 *
 * <p>Эффект накладывается попаданием дротика: уровень I/II/III (5/7/9 секунд)
 * равен уровню зачарования «Аметистовый конденсатор» на арбалете, из которого
 * стреляли. Пока эффект висит, каждый пройденный блок с шансом
 * {@link #DAMAGE_CHANCE} (25 %) снимает <b>0.5 сердца (1 HP)</b> — урон
 * магический, броня его не режет (как у {@link BleedingEffect}). Бросок идёт
 * на каждый блок отдельно, поэтому короткая пробежка может не стоить цели
 * ничего, а может снять сразу несколько сердец.
 *
 * <p>Кожаные ботинки полностью защищают от пыли: кристаллы впиваются в подошву, а не
 * в ноги, поэтому пока на цели надеты {@link Items#LEATHER_BOOTS} (в том числе
 * крашеные — цвет это лишь компонент, предмет тот же), урон не наносится вовсе.
 * Путь и частицы при этом продолжают считаться: видно, что эффект висит и
 * осыпается, просто не ранит.
 *
 * <p>Пройденный путь считается по шагам за тик, а не по расстоянию от точки
 * попадания: иначе стоящая на месте цель с «накопленным» смещением получала бы
 * урон просто за то, что её толкнули. Дробные блоки копятся в счётчике, поэтому
 * медленное движение тоже суммируется.
 *
 * <p>Урон идёт только за ходьбу по земле: пока цель в воздухе (прыжок, падение,
 * полёт) или стоит на жидкости, путь не копится, а точка слежения просто
 * перезаписывается. Иначе прыжок с обрыва снимал бы здоровье за каждый
 * пролетённый блок, хотя цель ни по чему не идёт.
 *
 * <p>Шаг больше {@link #MAX_STEP_PER_TICK} считается телепортом (рывок крюка,
 * «Фантомная рука», смена измерения) и не засчитывается — иначе один прыжок на
 * 35 блоков снял бы 17.5 сердца.
 *
 * <p>Состояние слежения живёт в persistent data сущности, поэтому переживает
 * сохранение мира и не требует отдельной карты UUID → позиция (её пришлось бы
 * чистить вручную). Ключи сбрасываются при первом наложении эффекта
 * ({@link #onEffectAdded}) и при удалении моба; повторное попадание дротика
 * лишь продлевает/усиливает эффект и продолжает слежение с последней точки.
 *
 * <p>Ванильные «спиральки» эффекта не рисуются: собственный
 * {@code visible = false} ставит дротик, а для всех остальных источников
 * (команда {@code /effect}, зелья, чужие моды) их гасит
 * {@code AmethystDustParticleHandler} через
 * {@code EffectParticleModificationEvent}. Единственная визуализация —
 * собственные частицы пыли (три вида: {@code amethyst_dust_glint},
 * {@code amethyst_dust_shimmer}, {@code amethyst_dust_spark}): по три пылинки
 * на каждый пройденный блок, вид выбирается на вспышку целиком, а число
 * вспышек за тик ограничено {@link #MAX_PARTICLE_STEPS}.
 */
public class AmethystDustEffect extends MobEffect {

    /** Длительность по уровню эффекта: I — 5 с, II — 7 с, III — 9 с. */
    private static final int[] DURATION_TICKS = {100, 140, 180};
    /** Урон за один сработавший блок: 1.0 HP == 0.5 сердца. */
    public static final float DAMAGE_PER_BLOCK = 1.0F;
    /**
     * Шанс, что пройденный блок действительно снимет здоровье: 25 %.
     *
     * <p>Бросок идёт на каждый блок отдельно, а не один на тик: при быстром
     * беге за тик иногда набегает больше одного блока, и каждый должен иметь
     * свой шанс. В среднем выходит 0.25 HP за блок — пыль бьёт реже, но
     * по-прежнему магическим уроном, который броня не режет.
     */
    public static final float DAMAGE_CHANCE = 0.25F;
    /** Шаг за тик выше этого — телепорт, а не ходьба: не засчитываем. */
    private static final double MAX_STEP_PER_TICK = 8.0D;
    /** Потолок вспышек частиц за тик (урон при этом не режется). */
    private static final int MAX_PARTICLE_STEPS = 8;
    /** Пылинок на одну вспышку: вместо одной точки — небольшое облачко. */
    private static final int PARTICLES_PER_STEP = 3;

    private static final String TAG_TRACKED = "HysDustTracked";
    private static final String TAG_GROUNDED = "HysDustGrounded";
    private static final String TAG_X = "HysDustX";
    private static final String TAG_Y = "HysDustY";
    private static final String TAG_Z = "HysDustZ";
    private static final String TAG_PARTIAL = "HysDustPartial";

    public AmethystDustEffect() {
        super(MobEffectCategory.HARMFUL, 0xC77DFF);
    }

    /** Длительность эффекта в тиках для уровня I–III. */
    public static int durationTicks(int level) {
        return DURATION_TICKS[Mth.clamp(level, 1, DURATION_TICKS.length) - 1];
    }

    /** Нужен тик каждый тик: путь считается по шагам между соседними тиками. */
    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity living, int amplifier) {
        if (living.level().isClientSide) {
            return true;
        }
        CompoundTag data = living.getPersistentData();
        Vec3 now = living.position();
        if (!data.getBoolean(TAG_TRACKED)) {
            // Первый тик после наложения — запоминаем точку и ждём следующего.
            remember(data, now, isStandingOnBlock(living));
            return true;
        }
        Vec3 last = new Vec3(data.getDouble(TAG_X), data.getDouble(TAG_Y), data.getDouble(TAG_Z));
        double step = now.distanceTo(last);
        boolean grounded = isStandingOnBlock(living);
        // Шаг засчитывается только если цель была на блоке и в этом тике тоже:
        // на тике приземления шаг включает весь полёт, и без проверки прошлого
        // тика падение с обрыва снимало бы здоровье за пролетённые блоки.
        boolean walkedOnGround = grounded && data.getBoolean(TAG_GROUNDED);
        remember(data, now, grounded);
        if (!walkedOnGround || step <= 0.0D || step > MAX_STEP_PER_TICK) {
            return true;
        }
        double travelled = data.getDouble(TAG_PARTIAL) + step;
        int blocks = (int) travelled;
        data.putDouble(TAG_PARTIAL, travelled - blocks);
        if (blocks <= 0) {
            return true;
        }
        hurt(living, blocks);
        spawnTrail(living, last, now, blocks);
        return true;
    }

    /** Новое попадание дротика: длительность обновлена — трекер начинается заново. */
    @Override
    public void onEffectAdded(LivingEntity living, int amplifier) {
        super.onEffectAdded(living, amplifier);
        if (living.level().isClientSide) {
            return;
        }
        CompoundTag data = living.getPersistentData();
        data.remove(TAG_PARTIAL);
        remember(data, living.position(), isStandingOnBlock(living));
    }

    @Override
    public void onMobRemoved(LivingEntity living, int amplifier, Entity.RemovalReason reason) {
        super.onMobRemoved(living, amplifier, reason);
        clear(living);
    }

    /**
     * Урон за пройденные блоки — магический, броня его не режет.
     *
     * <p>Каждый блок бросает {@link #DAMAGE_CHANCE} отдельно: в среднем выходит
     * 0.25 HP за блок, но разброс заметный — цель может проскочить несколько
     * блоков без урона, а может потерять сразу два сердца. Путь при этом
     * копится как раньше, частицы тоже идут на каждый блок: реже бьёт — не
     * значит реже пылит.
     *
     * <p>Кожаные ботинки отменяют урон целиком: проверка стоит до бросков, чтобы
     * защита не тратила «впустую» шансы и не зависела от порядка вычислений.
     * Прочая обувь (и любая другая броня) не помогает — пыль магическая.
     *
     * <p>{@code invulnerableTime} сбрасывается перед ударом: между тиками у цели
     * могли остаться i-frames от чужого попадания, и без сброса урон за блоки
     * просто проглатывался бы.
     */
    private static void hurt(LivingEntity living, int blocks) {
        if (wearsLeatherBoots(living)) {
            return;
        }
        int hits = 0;
        for (int i = 0; i < blocks; i++) {
            if (living.getRandom().nextFloat() < DAMAGE_CHANCE) {
                hits++;
            }
        }
        if (hits <= 0) {
            return;
        }
        living.invulnerableTime = 0;
        living.hurt(living.damageSources().magic(), hits * DAMAGE_PER_BLOCK);
    }

    /**
     * Надеты ли на цель кожаные ботинки — единственная защита от пыли.
     *
     * <p>Сравнивается именно предмет, а не слот: {@link EquipmentSlot#FEET}
     * проверяется через {@code getItemBySlot}, поэтому модовая обувь в этом же
     * слоте защитой не считается. Крашеные ботинки — тот же
     * {@link Items#LEATHER_BOOTS}, цвет лежит в компоненте {@code dyed_color},
     * так что отдельной проверки на цвет не нужно.
     */
    private static boolean wearsLeatherBoots(LivingEntity living) {
        ItemStack feet = living.getItemBySlot(EquipmentSlot.FEET);
        return feet.is(Items.LEATHER_BOOTS);
    }

    /**
     * Стоит ли цель на блоке: пол, ступень, лист — что угодно, кроме жидкости.
     *
     * <p>{@code onGround()} — ровно «опирается на твёрдое»: у жидкости нет
     * коллизии, поэтому стояние на поверхности воды/лавы сюда не попадает.
     * Дополнительные {@code isInWater()}/{@code isInLava()} отсекают стояние
     * по пояс в воде на дне: опора там жидкая.
     *
     * <p>Проверка блока под ногами намеренно не используется: у края блока
     * смещение вниз попадает в соседний воздух, и ходьба по краю давала бы
     * ложный отказ.
     */
    private static boolean isStandingOnBlock(LivingEntity living) {
        return living.onGround() && !living.isInWater() && !living.isInLava();
    }

    /**
     * Собственная частица пыли: три пылинки на каждый пройденный блок.
     *
     * <p>Вид пыли (блик, мерцание, искра) выбирается на каждую вспышку
     * отдельно, из {@link LivingEntity#getRandom()}: все три пылинки одной
     * вспышки — одного вида, а соседние вспышки отличаются. Так пыль не
     * превращается в «кашу» из трёх разных спрайтов в одной точке. Число
     * вспышек за тик ограничено {@link #MAX_PARTICLE_STEPS}, урон при этом
     * не режется.
     */
    private static void spawnTrail(LivingEntity living, Vec3 from, Vec3 to, int blocks) {
        if (!(living.level() instanceof ServerLevel server)) {
            return;
        }
        int steps = Math.min(blocks, MAX_PARTICLE_STEPS);
        for (int i = 1; i <= steps; i++) {
            // Делим на число вспышек, а не на число блоков: иначе при длинном
            // шаге (> MAX_PARTICLE_STEPS) все пылинки сбивались бы в начало.
            Vec3 at = from.lerp(to, (double) i / (double) steps);
            server.sendParticles(ModParticles.randomAmethystDust(living.getRandom()),
                    at.x, at.y + 0.1D, at.z,
                    PARTICLES_PER_STEP, 0.18D, 0.06D, 0.18D, 0.0D);
        }
    }

    private static void remember(CompoundTag data, Vec3 pos, boolean grounded) {
        data.putBoolean(TAG_TRACKED, true);
        data.putBoolean(TAG_GROUNDED, grounded);
        data.putDouble(TAG_X, pos.x);
        data.putDouble(TAG_Y, pos.y);
        data.putDouble(TAG_Z, pos.z);
    }

    private static void clear(LivingEntity living) {
        CompoundTag data = living.getPersistentData();
        data.remove(TAG_TRACKED);
        data.remove(TAG_GROUNDED);
        data.remove(TAG_X);
        data.remove(TAG_Y);
        data.remove(TAG_Z);
        data.remove(TAG_PARTIAL);
    }
}
