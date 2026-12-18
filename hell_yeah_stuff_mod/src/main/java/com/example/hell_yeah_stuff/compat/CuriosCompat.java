package com.example.hell_yeah_stuff.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Доступ к Curios через рефлексию: Curios объявлен обязательной зависимостью в
 * {@code neoforge.mods.toml} (9.x), но компайл-зависимости нет — так сборка не
 * ломается между минорными версиями API. Используется для проверки «надет ли
 * аксессуар в слот ремня» (блочный магазин, усиленная верёвка).
 *
 * <p>Поиск идёт в два шага: сначала быстрый {@code findFirstCurio}, а если его нет
 * в установленной версии Curios (или он вернул пусто) — перебор всех слотов через
 * {@code getCurios()}. Поэтому совместимость не ломается между версиями Curios.
 */
public final class CuriosCompat {

    /** Слот ремня: см. data/hell_yeah_stuff/curios/slots/belt.json. */
    public static final String BELT_SLOT = "belt";

    /** Слот спины: см. data/hell_yeah_stuff/curios/slots/back.json. */
    public static final String BACK_SLOT = "back";

    /**
     * Занятая ячейка Curios: имя слота, индекс внутри слота и сам стек.
     * {@code slot} — ключ из {@code getCurios()}, например {@code "belt"}.
     */
    public record CurioSlot(String slot, int index, ItemStack stack) {}

    private static boolean checked;
    private static Method getCuriosInventory;
    private static Method findFirstCurio;
    private static Method getCurios;
    private static Method stacksGetStacks;
    private static Method stacksGetSlots;
    private static Method stacksGetStackInSlot;
    private static Method stacksSetStackInSlot;
    private static Method setEquippedCurio;

    private CuriosCompat() {}

    public static boolean hasCurio(LivingEntity entity, Item item) {
        return !findCurio(entity, item).isEmpty();
    }

    /**
     * Кладёт предмет в первый слот указанного Curios-слота
     * ({@code ICuriosItemHandler#setEquippedCurio}). false — Curios нет,
     * слот не найден или версия API другая.
     */
    public static boolean equipCurio(LivingEntity entity, String slot, ItemStack stack) {
        if (entity == null || stack == null || stack.isEmpty() || slot == null || !resolve()) return false;
        if (setEquippedCurio == null) return false;
        Object inventory = inventory(entity);
        if (inventory == null) return false;
        try {
            setEquippedCurio.invoke(inventory, slot, 0, stack);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Возвращает ItemStack первого найденного Curios-предмета (или EMPTY). */
    public static ItemStack findCurio(LivingEntity entity, Item item) {
        return findCurioInSlot(entity, null, item);
    }

    /**
     * Перечисляет все занятые ячейки Curios вместе с их адресом (слот + индекс).
     * Нужно «связи души»: при смерти надо знать не только что надето, но и куда
     * это вернуть. Пустой список, если Curios нет.
     */
    @SuppressWarnings("unchecked")
    public static List<CurioSlot> listCurios(LivingEntity entity) {
        if (entity == null || !resolve() || getCurios == null) return List.of();
        Object inventory = inventory(entity);
        if (inventory == null) return List.of();

        List<CurioSlot> found = new ArrayList<>();
        try {
            Map<String, Object> curios = (Map<String, Object>) getCurios.invoke(inventory);
            if (curios == null) return List.of();
            for (Map.Entry<String, Object> entry : curios.entrySet()) {
                Object stacksHandler = entry.getValue();
                if (stacksHandler == null || stacksGetStacks == null) continue;
                Object stacks = stacksGetStacks.invoke(stacksHandler);
                if (stacks == null) continue;
                int slots = (Integer) stacksGetSlots.invoke(stacks);
                for (int i = 0; i < slots; i++) {
                    ItemStack stack = (ItemStack) stacksGetStackInSlot.invoke(stacks, i);
                    if (stack != null && !stack.isEmpty()) {
                        found.add(new CurioSlot(entry.getKey(), i, stack));
                    }
                }
            }
        } catch (Throwable ignored) {
            // Другая версия Curios — считаем, что аксессуаров нет.
        }
        return found;
    }

    /**
     * Кладёт стек в конкретную ячейку Curios (слот + индекс). Пустой стек
     * очищает ячейку — это нужно «связи души», которая снимает аксессуары
     * ещё до того, как ваниль начнёт их дропать.
     * false — Curios нет, слот не найден или API другой версии.
     */
    public static boolean setCurio(LivingEntity entity, String slot, int index, ItemStack stack) {
        if (entity == null || stack == null || slot == null || index < 0 || !resolve()) {
            return false;
        }
        if (getCurios == null || stacksGetStacks == null || stacksSetStackInSlot == null) return false;
        Object inventory = inventory(entity);
        if (inventory == null) return false;

        try {
            Map<String, Object> curios = (Map<String, Object>) getCurios.invoke(inventory);
            if (curios == null) return false;
            Object stacksHandler = curios.get(slot);
            if (stacksHandler == null) return false;
            Object stacks = stacksGetStacks.invoke(stacksHandler);
            if (stacks == null) return false;
            if (index >= (Integer) stacksGetSlots.invoke(stacks)) return false;

            stacksSetStackInSlot.invoke(stacks, index, stack);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Ищет предмет в конкретном Curios-слоте.
     *
     * @param slot идентификатор слота (например {@link #BELT_SLOT});
     *             {@code null} — искать во всех слотах
     */
    public static ItemStack findCurioInSlot(LivingEntity entity, String slot, Item item) {
        if (entity == null || item == null || !resolve()) return ItemStack.EMPTY;
        Object inventory = inventory(entity);
        if (inventory == null) return ItemStack.EMPTY;

        if (slot == null) {
            ItemStack direct = findByItem(inventory, item);
            if (!direct.isEmpty()) return direct;
        }
        return scan(inventory, slot, item);
    }

    private static Object inventory(LivingEntity entity) {
        try {
            Optional<?> handler = (Optional<?>) getCuriosInventory.invoke(null, entity);
            return handler == null ? null : handler.orElse(null);
        } catch (Throwable t) {
            return null;
        }
    }

    private static ItemStack findByItem(Object inventory, Item item) {
        if (findFirstCurio == null) return ItemStack.EMPTY;
        try {
            Optional<?> result = (Optional<?>) findFirstCurio.invoke(inventory, item);
            if (result == null || result.isEmpty()) return ItemStack.EMPTY;
            Object slotResult = result.get();
            ItemStack found = (ItemStack) slotResult.getClass().getMethod("stack").invoke(slotResult);
            return found == null ? ItemStack.EMPTY : found;
        } catch (Throwable t) {
            return ItemStack.EMPTY;
        }
    }

    @SuppressWarnings("unchecked")
    private static ItemStack scan(Object inventory, String slot, Item item) {
        if (getCurios == null) return ItemStack.EMPTY;
        try {
            Map<String, Object> curios = (Map<String, Object>) getCurios.invoke(inventory);
            if (curios == null) return ItemStack.EMPTY;
            for (Map.Entry<String, Object> entry : curios.entrySet()) {
                if (slot != null && !slot.equals(entry.getKey())) continue;
                ItemStack found = scanStacks(entry.getValue(), item);
                if (!found.isEmpty()) return found;
            }
        } catch (Throwable ignored) {
            // Другая версия Curios — считаем, что аксессуара нет.
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack scanStacks(Object stacksHandler, Item item) {
        if (stacksHandler == null || stacksGetStacks == null) return ItemStack.EMPTY;
        try {
            Object stacks = stacksGetStacks.invoke(stacksHandler);
            if (stacks == null) return ItemStack.EMPTY;
            int slots = (Integer) stacksGetSlots.invoke(stacks);
            for (int i = 0; i < slots; i++) {
                ItemStack stack = (ItemStack) stacksGetStackInSlot.invoke(stacks, i);
                if (stack != null && !stack.isEmpty() && stack.is(item)) return stack;
            }
        } catch (Throwable ignored) {
            // см. выше
        }
        return ItemStack.EMPTY;
    }

    private static boolean resolve() {
        if (!checked) {
            checked = true;
            try {
                Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                Class<?> handler = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                getCuriosInventory = api.getMethod("getCuriosInventory", LivingEntity.class);
                getCurios = handler.getMethod("getCurios");
                try {
                    findFirstCurio = handler.getMethod("findFirstCurio", Item.class);
                } catch (Throwable ignored) {
                    findFirstCurio = null;
                }
                Class<?> stacksHandler = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
                Class<?> dynamic = Class.forName("top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler");
                stacksGetStacks = stacksHandler.getMethod("getStacks");
                stacksGetSlots = dynamic.getMethod("getSlots");
                stacksGetStackInSlot = dynamic.getMethod("getStackInSlot", int.class);
                try {
                    // IDynamicStackHandler#setStackInSlot(int, ItemStack) — нужен,
                    // чтобы снять аксессуар и чтобы вернуть его на место.
                    stacksSetStackInSlot = dynamic.getMethod("setStackInSlot", int.class, ItemStack.class);
                } catch (Throwable ignored) {
                    stacksSetStackInSlot = null;
                }
                try {
                    setEquippedCurio = handler.getMethod("setEquippedCurio", String.class, int.class, ItemStack.class);
                } catch (Throwable ignored) {
                    setEquippedCurio = null;
                }
            } catch (Throwable t) {
                getCuriosInventory = null;
                findFirstCurio = null;
                getCurios = null;
                stacksGetStacks = null;
                stacksGetSlots = null;
                stacksGetStackInSlot = null;
                stacksSetStackInSlot = null;
                setEquippedCurio = null;
            }
        }
        return getCuriosInventory != null && (getCurios != null || findFirstCurio != null);
    }
}

