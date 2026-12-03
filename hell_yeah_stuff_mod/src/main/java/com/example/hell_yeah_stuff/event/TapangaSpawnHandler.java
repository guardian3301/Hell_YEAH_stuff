package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.config.CommonConfig;
import com.example.hell_yeah_stuff.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Малахитовая тапанга у разбойников с топором.
 *
 * <p>По спецификации предмет «появляется только у разбойников с топорами в
 * 1/5 случаев». Разбойник с топором — это {@code Vindicator}: его
 * {@code populateDefaultEquipmentSlots} выдаёт железный топор. Проверка идёт
 * по классу {@link AxeItem} в главной руке, поэтому под правило попадает любой
 * иллиягер с топором (в том числе выданным командой), а не только ванильный
 * разоритель.
 *
 * <p><b>Порядок двух проверок важен.</b> Тапанга сама наследует
 * {@link AxeItem} (см. {@code MalachiteTapangaItem}), поэтому первая проверка
 * пропускает и её. Вторая — {@code is(MALACHITE_TAPANGA)} — обязана стоять
 * ДО броска шанса: без неё иллиягер, уже вооружённый тапангой (повторный
 * джойн, выданная командой, подобранная с земли), проходил бы проверку как
 * «разбойник с топором» и мог бы получить второй бросок.
 *
 * <p><b>Почему не {@code FinalizeSpawnEvent}.</b> Событие приходит ДО
 * {@code Mob#finalizeSpawn}, а топор ставится внутри него
 * ({@code Vindicator#populateDefaultEquipmentSlots}) — выданная там тапанга
 * была бы затёрта топором. {@link EntityJoinLevelEvent} срабатывает уже после
 * окончательной экипировки, поэтому замена держится.
 *
 * <p>С диска прочитанных мобов не трогаем: их снаряжение уже сохранено в NBT,
 * и повторный бросок шанса менял бы предмет при каждой загрузке чанка.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class TapangaSpawnHandler {

    private TapangaSpawnHandler() {}

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof Raider raider)) return;
        if (!(raider instanceof Mob mob)) return;
        if (raider.level() == null || raider.level().isClientSide) return;

        // Правило только для тех, кто реально держит топор.
        ItemStack mainHand = raider.getMainHandItem();
        if (!(mainHand.getItem() instanceof AxeItem)) return;
        // Уже с тапангой (повторный джойн) — второй бросок не нужен.
        if (mainHand.is(ModItems.MALACHITE_TAPANGA.get())) return;

        if (!rollSpawnChance(mob)) return;

        ItemStack tapanga = new ItemStack(ModItems.MALACHITE_TAPANGA.get());
        raider.setItemSlot(EquipmentSlot.MAINHAND, tapanga);
        // Топор у разорителя не выпадает, а тапанга — именной лут: без
        // ненулевого шанса её нельзя было бы получить вообще.
        mob.setDropChance(EquipmentSlot.MAINHAND, (float) dropChance());
    }

    /** Бросок 1/5 (настраивается через {@code tapanga_vindicator_chance}). */
    private static boolean rollSpawnChance(Mob mob) {
        double chance;
        try {
            chance = CommonConfig.INSTANCE.tapangaVindicatorChance.get();
        } catch (Throwable ignored) {
            chance = 0.2D;
        }
        return chance > 0.0D && mob.getRandom().nextDouble() < chance;
    }

    /** Шанс выпадения тапанги из убитого разбойника. */
    private static double dropChance() {
        try {
            return CommonConfig.INSTANCE.tapangaDropChance.get();
        } catch (Throwable ignored) {
            return 1.0D;
        }
    }
}
