package com.example.hell_yeah_stuff.client;

import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Клиентский кеш «кто носит тактическую кобуру и что в ней лежит».
 * Наполняется пакетом {@link com.example.hell_yeah_stuff.network.HolsterSyncPayload};
 * читается рендер-слоями кобуры и HUD.
 *
 * <p>Два независимых признака:
 * <ul>
 *   <li>{@link #isWorn} — кобура надета в слот ремня (ремень и подсумок на теле);</li>
 *   <li>{@link #get} — что в ней лежит (предмет на бедре и слот в HUD).</li>
 * </ul>
 * Их нельзя свести к одному: пустая надетая кобура — это «надета, но пуста»,
 * ремень на теле виден, а предмета нет. Поэтому признак надетости хранится
 * отдельно, а не выводится из содержимого.
 */
public final class ClientHolsterData {

    private static final Map<UUID, ItemStack> HOLSTERED = new HashMap<>();
    private static final Set<UUID> WORN = new HashSet<>();

    public static void update(UUID playerId, boolean worn, ItemStack holstered) {
        if (worn) {
            WORN.add(playerId);
        } else {
            WORN.remove(playerId);
        }
        if (holstered == null || holstered.isEmpty()) {
            HOLSTERED.remove(playerId);
        } else {
            HOLSTERED.put(playerId, holstered.copy());
        }
    }

    /** Надета ли кобура в слот ремня. */
    public static boolean isWorn(UUID playerId) {
        return WORN.contains(playerId);
    }

    public static ItemStack get(UUID playerId) {
        return HOLSTERED.getOrDefault(playerId, ItemStack.EMPTY);
    }

    public static void clear() {
        HOLSTERED.clear();
        WORN.clear();
    }

    private ClientHolsterData() {}
}
