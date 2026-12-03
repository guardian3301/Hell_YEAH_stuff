package com.example.hell_yeah_stuff.item;

import com.example.hell_yeah_stuff.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

import java.util.List;

/**
 * Малахитовая тапанга — топор, который «набирает» удар за удар.
 *
 * <p>Заряды живут в стеке ({@link ModDataComponents#TAPANGA_CHARGE}): каждый
 * удар по врагу добавляет один, максимум {@link #MAX_CHARGE}. Стадия заряда
 * задаёт текстуру во всех трёх рендерах — в руке, в инвентаре и в кобуре
 * (предикат {@code hell_yeah_stuff:charge} в моделях предмета).
 *
 * <p>На третьем заряде удар бьёт на {@link #MAX_CHARGE_DAMAGE_BONUS} сильнее
 * и лечит владельца на {@link #MAX_CHARGE_HEAL}. Прибавка к урону считается в
 * {@link #getAttackDamageBonus}: хук не получает стек, поэтому оружие берётся
 * из источника урона. Лечение — в {@link #postHurtEnemy}, то есть уже после
 * расчёта урона: удар, который ДОВОДИТ заряд до третьего, бонуса ещё не даёт.
 *
 * <p><b>Почему топор, а не меч.</b> Наследование от {@link AxeItem} даёт
 * предмету всё поведение топора сразу и без копирования кода: компонент
 * {@code TOOL} с правилом «копает и дропает всё из {@code #minecraft:mineable/axe}
 * со скоростью тира», окорку брёвен и снятие воска/патины по ПКМ
 * ({@link AxeItem#useOn}) и правильные действия инструмента
 * ({@link AxeItem#canPerformAction}). Зачарования при этом выдаются не классом,
 * а тегами: {@code #minecraft:axes} в {@code data/minecraft/tags/item/axes.json}
 * втягивает предмет в {@code enchantable/sharp_weapon} (Острота),
 * {@code enchantable/weapon} (Небесная кара, Бич членистоногих),
 * {@code enchantable/mining} (Эффективность), {@code enchantable/mining_loot}
 * (Удача, Шёлковое касание), {@code enchantable/durability} (Прочность,
 * Починка) и {@code enchantable/vanishing} (Проклятие утраты).
 *
 * <p>Чего тапанга <b>не</b> получает — ровно того, чего не получает ванильный
 * топор: Добыча, Разящий клинок, Огненный аспект и Отдача привязаны к
 * {@code enchantable/sword} (то есть к {@code #minecraft:swords}) и на топоры
 * не распространяются. Это осознанно: предмет должен быть топором, а не
 * «мечом с топорной механикой».
 *
 * <p>Побочный, но полезный эффект: {@code #minecraft:axes} — это ещё и условие
 * собственного зачарования мода «Подлый удар»
 * ({@code hell_yeah_stuff:sneaky_strike}), поэтому тапанга теперь работает с
 * {@code event/BackstabHandler} и умеет бить в спину с кровотечением.
 *
 * <p>Больше ничего к топору не добавлено: предмет рубит дерево как обычный
 * топор, по одному бревну за удар. Никакой валки ствола нет.
 */
public class MalachiteTapangaItem extends AxeItem {

    /** Максимум зарядов. */
    public static final int MAX_CHARGE = 3;

    /**
     * Урон удара. Это модификатор ATTACK_DAMAGE: базовый урон игрока 1.0,
     * итог 1.0 + 5.0 = 6.0 (как у железного меча).
     */
    public static final float ATTACK_DAMAGE = 5.0F;
    /** Скорость атаки 1.6 — поправка к базовым 4.0 игрока. */
    public static final float ATTACK_SPEED = -2.4F;
    /** Прочность тапанги. */
    public static final int DURABILITY = 1312;
    /** Лечение владельца на третьем заряде — 4 единицы (2 сердца). */
    public static final float MAX_CHARGE_HEAL = 4.0F;
    /** Прибавка к урону на третьем заряде — 4 единицы. */
    public static final float MAX_CHARGE_DAMAGE_BONUS = 4.0F;
    /**
     * Скорость копания — как у железного топора. Это множитель ко времени
     * разрушения блоков из {@code #minecraft:mineable/axe}; без него топор
     * ломал бы брёвна со скоростью руки.
     */
    public static final float DIG_SPEED = 6.0F;

    /**
     * Материал тапанги: прочность из тира, бонуса к урону нет — урон задан
     * атрибутом предмета. Чинится аметистовым осколком (малахит — самоцвет).
     * Уровень зачарования 18 — как у железа: тапанга не «магический» предмет.
     */
    public static final SimpleTier TIER = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL,
            DURABILITY, DIG_SPEED, 0.0F, 18, () -> Ingredient.of(Items.AMETHYST_SHARD));

    public MalachiteTapangaItem(Properties properties) {
        super(TIER, properties);
    }

    /**
     * Атрибуты: урон 6, скорость атаки 1.6. Считаются
     * {@link DiggerItem#createAttributes} — тем же способом, что и у ванильных
     * топоров, поэтому поведение модификаторов совпадает с ними.
     */
    public static Properties createProperties() {
        return new Item.Properties()
                .stacksTo(1)
                .attributes(DiggerItem.createAttributes(TIER, ATTACK_DAMAGE, ATTACK_SPEED));
    }

    // ------------------------------------------------------------------
    // Заряды
    // ------------------------------------------------------------------

    /** Текущие заряды стака (0–{@link #MAX_CHARGE}); нет компонента — ноль. */
    public static int charge(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.TAPANGA_CHARGE.get(), 0);
    }

    /** Стак на третьем (максимальном) заряде. */
    public static boolean isFullyCharged(ItemStack stack) {
        return charge(stack) >= MAX_CHARGE;
    }

    /**
     * Ставит заряды в пределах 0–{@link #MAX_CHARGE}.
     * Ноль снимает компонент целиком, чтобы «пустой» стак оставался
     * идентичен только что скрафченному (и не носил лишний NBT).
     */
    public static void setCharge(ItemStack stack, int value) {
        int clamped = Math.max(0, Math.min(MAX_CHARGE, value));
        if (clamped == 0) {
            stack.remove(ModDataComponents.TAPANGA_CHARGE.get());
        } else {
            stack.set(ModDataComponents.TAPANGA_CHARGE.get(), clamped);
        }
    }

    // ------------------------------------------------------------------
    // Боевые хуки
    // ------------------------------------------------------------------

    /**
     * Прибавка к урону на третьем заряде.
     *
     * <p>Хук не получает стек, поэтому оружие берётся из источника урона:
     * {@code Player#attack} передаёт {@code playerAttack(this)}, у которого
     * {@code getDirectEntity()} — сам бьющий. Читается его главная рука.
     * Если тапангу держат не в главной руке (вторая рука, моб), прибавки нет.
     */
    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (!(source.getDirectEntity() instanceof LivingEntity attacker)) {
            return 0.0F;
        }
        ItemStack weapon = attacker.getMainHandItem();
        return weapon.getItem() == this && isFullyCharged(weapon)
                ? MAX_CHARGE_DAMAGE_BONUS : 0.0F;
    }

    /**
     * Удар по врагу: заряды растут, на третьем — лечение владельца.
     *
     * <p>Только сервер: заряд синхронизируется вместе со стеком, а двойной
     * инкремент на клиенте дал бы «скачок» через стадию.
     *
     * <p>Топор тратит за удар 2 прочности ({@code DiggerItem#postHurtEnemy}),
     * поэтому после {@code super} стек может оказаться пустым. Запись заряда в
     * пустой стек создала бы компонент у несуществующего предмета, поэтому
     * пустой стек сразу выходит.
     *
     * <p>Проверка «уже полон» стоит ДО инкремента: удар, доводящий заряд до
     * третьего, бонуса и лечения ещё не даёт — они начинаются со следующего.
     */
    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.postHurtEnemy(stack, target, attacker);
        if (attacker.level().isClientSide || stack.isEmpty()) {
            return;
        }
        if (isFullyCharged(stack)) {
            setCharge(stack, 0);
            if (attacker instanceof Player player) {
                player.heal(MAX_CHARGE_HEAL);
            }
            attacker.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.6F);
            return;
        }
        int next = charge(stack) + 1;
        setCharge(stack, next);
        // Звук подсказывает стадию: чем выше заряд, тем выше тон.
        attacker.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 0.8F + 0.25F * next);
    }

    /** Эффект следующего попадания при полном заряде. */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (isFullyCharged(stack)) {
            tooltip.add(Component.translatable("tooltip.hell_yeah_stuff.tapanga.full",
                            (int) MAX_CHARGE_DAMAGE_BONUS, (int) MAX_CHARGE_HEAL)
                    .withStyle(ChatFormatting.DARK_GREEN));
        }
    }
}
