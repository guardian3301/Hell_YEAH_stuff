package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.compat.CuriosCompat;
import com.example.hell_yeah_stuff.item.TacticalHolsterItem;
import com.example.hell_yeah_stuff.registry.ModEnchantments;
import com.example.hell_yeah_stuff.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * «Связь души»: зачарованная кобура не выпадает при смерти и возвращается
 * в слот ремня при респавне — вместе с содержимым (оно живёт в компоненте
 * стека кобуры, поэтому сохраняется само).
 *
 * <p>Как устроено: Curios при смерти добавляет аксессуары в обычный
 * {@link LivingDropsEvent} (проверено по curios-neoforge-9.5.1). Обработчик
 * с приоритетом {@link EventPriority#LOWEST} срабатывает после Curios, забирает
 * зачарованную кобуру из дропа и прячет её копию в {@link #PENDING} до
 * респавна. На {@link PlayerEvent.PlayerRespawnEvent} (приоритет
 * {@link EventPriority#HIGHEST}, то есть до синка в
 * {@link HolsterHandler#onRespawn}) кобура надевается обратно в слот ремня;
 * если Curios недоступен или слот занят — падает в обычный инвентарь.
 *
 * <p>Выход с экрана смерти (без респавна) запись теряет — при следующем входе
 * игрок появится без кобуры, как умер. Это осознанное упрощение: связка
 * «смерть → респавн» покрывается полностью, а хранение между сессиями
 * потребовало бы персиста состояния в игрока.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class SoulBoundHandler {

    /** Отложенные кобуры: UUID игрока → стек, снятый с дропа при смерти. */
    private static final Map<UUID, ItemStack> PENDING = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Iterator<ItemEntity> drops = event.getDrops().iterator();
        while (drops.hasNext()) {
            ItemStack stack = drops.next().getItem();
            if (stack.getItem() != ModItems.TACTICAL_HOLSTER.get()) continue;
            if (ModEnchantments.level(stack, ModEnchantments.SOUL_BOUND) <= 0) continue;

            drops.remove();
            PENDING.put(player.getUUID(), stack.copy());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ItemStack holster = PENDING.remove(player.getUUID());
        if (holster == null || holster.isEmpty()) return;

        if (!CuriosCompat.equipCurio(player, CuriosCompat.BELT_SLOT, holster)) {
            // Слота нет или занят — кобура хотя бы остаётся у игрока.
            if (!player.getInventory().add(holster)) {
                player.drop(holster, false);
            }
        }
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }

    private SoulBoundHandler() {}
}
