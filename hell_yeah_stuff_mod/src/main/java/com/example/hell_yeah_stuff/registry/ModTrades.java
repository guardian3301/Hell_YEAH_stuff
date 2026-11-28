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
 * <p><b>Странствующий торговец</b> — магическая роба (она же скрытная накидка)
 * в пуле редких сделок. Ванильный пул редких сделок — плоский массив из
 * 6 записей, из которого торговец берёт ОДНУ запись через
 * {@code random.nextInt(length)}. Весов у записей нет, поэтому вес сделки
 * задаётся числом её копий в пуле: {@code MAGIC_ROBE_RARE_COPIES} копий дают
 * шанс {@code 4 / (6 + 4)} = 40 % за визит вместо прежних {@code 1 / 7} ≈ 14 %.
 *
 * <p><b>Лучник (fletcher)</b> — арбалеты мода и боезапас к ним, по уровню
 * профессии: боезапас рано и дёшево, арбалеты — как «экспертные» товары
 * уровня 4–5 (мульти-арбалет у эксперта, рельсовый у мастера).
 *
 * <p>Крафта у робы по-прежнему нет: только редкая сделка торговца и лут-таблица
 * охотничьего схрона ({@code data/hell_yeah_stuff/loot_table/chests/hunters_stash.json}).
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class ModTrades {

    /**
     * Сколько копий сделки кладём в пул редких сделок торговца.
     * Редкая сделка выбирается равномерно, поэтому копии = вес.
     */
    private static final int MAGIC_ROBE_RARE_COPIES = 4;

    @SubscribeEvent
    static void onWandererTrades(WandererTradesEvent event) {
        for (int copy = 0; copy < MAGIC_ROBE_RARE_COPIES; copy++) {
            // Цена 8 изумрудов, 1 роба за сделку, 2 использования за визит.
            event.getRareTrades().add(new VillagerTrades.ItemsForEmeralds(
                    ModItems.STEALTH_CLOAK.get(), 8, 1, 2, 5));
        }
    }

    @SubscribeEvent
    static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != VillagerProfession.FLETCHER) {
            return;
        }
        // Уровень 1 — обычные болты: расходник, самый дешёвый товар.
        event.getTrades().get(1).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.BOLT.get(), 1, 16, 16, 2));
        // Уровень 2 — железные дротики и цепкий болт (крюк-кошка).
        event.getTrades().get(2).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.IRON_DART.get(), 1, 16, 16, 5));
        event.getTrades().get(2).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.GRAPPLE_BOLT.get(), 2, 4, 12, 5));
        // Уровень 3 — взрывные болты.
        event.getTrades().get(3).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.EXPLOSIVE_BOLT.get(), 3, 8, 12, 10));
        // Уровень 4 (эксперт) — мульти-арбалет.
        event.getTrades().get(4).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.MULTI_CROSSBOW.get(), 8, 1, 3, 15));
        // Уровень 5 (мастер) — рельсовый арбалет и аметистовые дротики.
        event.getTrades().get(5).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.RAIL_CROSSBOW.get(), 12, 1, 2, 30));
        event.getTrades().get(5).add(new VillagerTrades.ItemsForEmeralds(
                ModItems.AMETHYST_DART.get(), 3, 8, 12, 30));
    }

    private ModTrades() {}
}
