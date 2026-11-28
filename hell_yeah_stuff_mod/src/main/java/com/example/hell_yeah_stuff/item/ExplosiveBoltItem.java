package com.example.hell_yeah_stuff.item;

import com.example.hell_yeah_stuff.entity.ExplosiveBoltEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Взрывной болт — детонирует через 3 секунды после попадания. */
public class ExplosiveBoltItem extends ArrowItem {

    public ExplosiveBoltItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
        return new ExplosiveBoltEntity(level, shooter, ammo.copyWithCount(1), weapon);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        ExplosiveBoltEntity bolt = new ExplosiveBoltEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1));
        bolt.pickup = AbstractArrow.Pickup.ALLOWED;
        return bolt;
    }
}
