package com.example.hell_yeah_stuff.entity;

import com.example.hell_yeah_stuff.effect.AmethystDustEffect;
import com.example.hell_yeah_stuff.registry.ModEnchantments;
import com.example.hell_yeah_stuff.registry.ModEntities;
import com.example.hell_yeah_stuff.registry.ModItems;
import com.example.hell_yeah_stuff.registry.ModMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Аметистовый дротик — синтезируется зачарованием «Аметистовый конденсатор».
 *
 * <p>Урон — половина от железного дротика (1.5 вместо 3.0), свист общий
 * с базовым классом. При попадании в сущность цель получает эффект
 * «Аметистовая пыль»: каждый пройденный по земле блок с шансом 25 % снимает
 * 0.5 сердца, но кожаные ботинки гасят урон полностью
 * (см. {@link AmethystDustEffect}).
 *
 * <p>Уровень эффекта равен уровню чары «Аметистовый конденсатор» на оружии,
 * из которого стреляли (I–III → 5/7/9 секунд). Дротик, купленный у лучника
 * или выбитый лутом, летит без чары — тогда эффект вешается минимальным,
 * I уровнем. Подобрать дротик нельзя — он не существует как крафт.
 */
public class AmethystDartEntity extends IronDartEntity {

    /** Урон дротика: половина железного (3.0 → 1.5). */
    public static final double DAMAGE = IronDartEntity.DAMAGE * 0.5D;
    /** Максимальный уровень эффекта (совпадает с max_level «Аметистового конденсатора»). */
    private static final int MAX_DUST_LEVEL = 3;

    public AmethystDartEntity(EntityType<? extends AmethystDartEntity> type, Level level) {
        super(type, level);
        this.setBaseDamage(DAMAGE);
    }

    public AmethystDartEntity(Level level, LivingEntity shooter, ItemStack pickupStack,
                              @Nullable ItemStack firedFromWeapon) {
        super(ModEntities.AMETHYST_DART.get(), level, shooter, pickupStack, firedFromWeapon);
        this.setBaseDamage(DAMAGE);
        this.pickup = Pickup.DISALLOWED;
    }

    public AmethystDartEntity(Level level, double x, double y, double z, ItemStack pickupStack) {
        super(ModEntities.AMETHYST_DART.get(), level, x, y, z, pickupStack);
        this.setBaseDamage(DAMAGE);
        this.pickup = Pickup.DISALLOWED;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.AMETHYST_DART.get());
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide || !(result.getEntity() instanceof LivingEntity target)) {
            return;
        }
        int level = dustLevel();
        // visible = false: ванильные «спиральки» эффекта не рисуются,
        // единственная визуализация — своя частица AmethystDustEffect.
        target.addEffect(new MobEffectInstance(ModMobEffects.AMETHYST_DUST,
                        AmethystDustEffect.durationTicks(level),
                        level - 1, false, false, true),
                this.getOwner());
    }

    /**
     * Уровень эффекта I–III: уровень «Аметистового конденсатора» на оружии.
     * Без чары (дротик из торговли, лута или раздатчика) — минимальный I уровень.
     */
    private int dustLevel() {
        ItemStack weapon = this.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            return 1;
        }
        int level = ModEnchantments.level(weapon, ModEnchantments.AMETHYST_CONDENSER);
        return Math.max(1, Math.min(MAX_DUST_LEVEL, level));
    }
}

