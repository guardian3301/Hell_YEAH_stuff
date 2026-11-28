package com.example.hell_yeah_stuff.item;

import com.example.hell_yeah_stuff.entity.AmethystDartEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Аметистовый дротик — боеприпас рельсового арбалета.
 *
 * <p>Скрафтить его нельзя: в ложе арбалета дротик кладёт зачарование
 * «Аметистовый конденсатор», а готовым он продаётся у лучника-мастера
 * (см. {@code ModTrades}). В креативные вкладки дротик не добавлен —
 * это добываемый в игре расходник, а не предмет для выдачи.
 */
public class AmethystDartItem extends ArrowItem {

    public AmethystDartItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
        return new AmethystDartEntity(level, shooter, ammo.copyWithCount(1), weapon);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        AmethystDartEntity bolt = new AmethystDartEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1));
        bolt.pickup = AbstractArrow.Pickup.DISALLOWED;
        return bolt;
    }
}
