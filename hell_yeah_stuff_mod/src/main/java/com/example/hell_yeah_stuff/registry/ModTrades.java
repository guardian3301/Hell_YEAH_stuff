package com.example.hell_yeah_stuff.registry;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * Торговля мода.
 *
 * <p><b>Странствующий торговец</b> — редкая сделка: скрытная накидка за 8
 * изумрудов, два раза за визит. Ванильный пул редких сделок небольшой, так
 * что накидка выпадает нечасто — она и должна быть находкой.
 *
 * <p><b>Лучник (fletcher)</b> — арбалеты мода и боезапас к ним, по уровню
 * профессии: боезапас рано и дёшево, арбалеты — как «экспертные» товары
 * уровня 4–5 (мульти-арбалет у эксперта, рельсовый у мастера).
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class ModTrades {

    @SubscribeEvent
    static void onWandererTrades(WandererTradesEvent event) {
        event.getRareTrades().add(new VillagerTrades.ItemsForEmeralds(
                ModItems.STEALTH_CLOAK.get(), 8, 1, 2, 5));
    }

    @SubscribeEvent
    static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != VillagerProfession.FLETCHER) {
            return;
        }
        // Уровень 1 — обычные дротики: расходник, самый дешёвый товар.
        event.getTrades().get(1).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.DART.get(), 1, 16, 16, 2));
        // Уровень 2 — болты и цепкий дротик (крюк-кошка).
        event.getTrades().get(2).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.IRON_BOLT.get(), 1, 16, 16, 5));
        event.getTrades().get(2).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.GRAPPLE_DART.get(), 2, 4, 12, 5));
        // Уровень 3 — взрывные и аметистовые дротики.
        event.getTrades().get(3).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.EXPLOSIVE_DART.get(), 3, 8, 12, 10));
        event.getTrades().get(3).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.AMETHYST_DART.get(), 2, 8, 12, 10));
        // Уровень 4 (эксперт) — мульти-арбалет.
        event.getTrades().get(4).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.MULTI_CROSSBOW.get(), 8, 1, 3, 15));
        // Уровень 5 (мастер) — рельсовый арбалет и аметистовые болты.
        event.getTrades().get(5).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.RAIL_CROSSBOW.get(), 12, 1, 2, 30));
        event.getTrades().get(5).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.AMETHYST_BOLT.get(), 3, 8, 12, 30));
    }

    private ModTrades() {}
}
