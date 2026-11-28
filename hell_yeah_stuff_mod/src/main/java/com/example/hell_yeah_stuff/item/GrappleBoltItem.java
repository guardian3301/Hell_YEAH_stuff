package com.example.hell_yeah_stuff.item;

import com.example.hell_yeah_stuff.entity.GrappleBoltEntity;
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
 * Цепкий болт — боеприпас для мульти-арбалета.
 * Одноразовый; один крюк за раз — новый выстрел снимает предыдущий.
 */
public class GrappleBoltItem extends ArrowItem {

    public GrappleBoltItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
        // «Один крюк за раз»: старый болт исчезает при новом выстреле.
        // Заякоренный берём из реестра (он может висеть в Sable-плоте за
        // тысячи блоков), летящие рядом добираем локальным поиском.
        if (shooter instanceof net.minecraft.world.entity.player.Player player) {
            GrappleBoltEntity active = GrappleBoltEntity.findActive(level, player);
            if (active != null) {
                active.discard();
            }
        }
        for (GrappleBoltEntity old : level.getEntitiesOfClass(GrappleBoltEntity.class,
                shooter.getBoundingBox().inflate(128.0D), bolt -> bolt.getOwner() == shooter)) {
            old.discard();
        }
        return new GrappleBoltEntity(level, shooter, ammo.copyWithCount(1), weapon);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        GrappleBoltEntity bolt = new GrappleBoltEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1));
        bolt.pickup = AbstractArrow.Pickup.DISALLOWED;
        return bolt;
    }
}
