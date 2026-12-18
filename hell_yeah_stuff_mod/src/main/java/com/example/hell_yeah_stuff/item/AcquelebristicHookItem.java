package com.example.hell_yeah_stuff.item;

import com.example.hell_yeah_stuff.entity.AcquelebristicHookEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** Independent of the crossbow's grapple ammunition. */
public class AcquelebristicHookItem extends Item {
    public AcquelebristicHookItem(Properties properties) { super(properties); }

    @Override
    public int getEnchantmentValue() { return 14; }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide) {
            ItemStack deployed = takeHook(stack, attacker, EquipmentSlot.MAINHAND);
            if (!deployed.isEmpty()) {
                var hook = new AcquelebristicHookEntity(attacker.level(), attacker, deployed);
                hook.attach(target);
                if (!attacker.level().addFreshEntity(hook)) attacker.spawnAtLocation(deployed);
            }
        }
        return true;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability == ItemAbilities.AXE_STRIP || super.canPerformAction(stack, ability);
    }

    private static ItemStack takeHook(ItemStack stack, LivingEntity owner, EquipmentSlot slot) {
        stack.hurtAndBreak(1, owner, slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = stack.copyWithCount(1);
        stack.shrink(1);
        return result;
    }
}