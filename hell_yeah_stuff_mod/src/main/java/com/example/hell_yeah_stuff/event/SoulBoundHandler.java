package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.compat.CuriosCompat;
import com.example.hell_yeah_stuff.registry.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * «Связь души»: зачарованная броня и Curios-аксессуары переживают смерть и
 * возвращаются на прежние места — вместе с содержимым (оно живёт в компонентах
 * стека, поэтому сохраняется само: рюкзак приходит со своим инвентарём, кобура
 * — с вложенным оружием).
 *
 * <p>Снаряжение снимается прямо на {@link LivingDeathEvent} с приоритетом
 * {@link EventPriority#LOWEST}, то есть последним: смерть, отменённую «тотемом»
 * другого мода, обработчик уже не увидит и ничего не тронет. Снимать надо
 * именно до дропа — тогда неважно, каким путём предмет попал бы в мир
 * (ванильный {@code Inventory#dropAll}, Curios или могильный мод): слот пуст,
 * и дропа не будет. Обратная сторона: если снять не удалось (Curios другой
 * версии), предмет не запоминается — иначе он существовал бы дважды.
 *
 * <p>Снимок пишется в {@code PlayerPersisted} — единственную часть NBT игрока,
 * которую ваниль переносит на нового игрока в {@code restoreFrom}. Поэтому
 * выход с экрана смерти не отнимает снаряжение: оно вернётся при входе.
 * Восстановление вызывается и на респавне, и на входе; запись снимается до
 * выдачи предметов, так что дважды они не появятся.
 *
 * <p>Проклятие «Исчезновение» проверяется тем же компонентом, что и в
 * {@code Player#destroyVanishingCursedItems}: такой предмет ваниль уничтожает
 * намеренно, и спасать его нельзя. При {@code keepInventory} и в режиме
 * наблюдателя обработчик молчит — там дропа нет вовсе.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class SoulBoundHandler {

    /** Слоты, которые проверяются на «связь души» и восстанавливаются первыми. */
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    /** Ключ списка отложенного снаряжения внутри {@code PlayerPersisted}. */
    private static final String STORE = "hell_yeah_stuff:soul_bound";

    private static final String ARMOR_SLOT = "ArmorSlot";
    private static final String CURIO_SLOT = "CurioSlot";
    private static final String CURIO_INDEX = "CurioIndex";
    private static final String STACK = "Stack";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Наблюдатель ничего не дропает, keepInventory сохраняет инвентарь сам.
        if (player.isSpectator()) return;
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;

        ListTag entries = new ListTag();

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!keepsOnDeath(stack)) continue;
            entries.add(serialize(player, slot, null, -1, stack));
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        for (CuriosCompat.CurioSlot curio : CuriosCompat.listCurios(player)) {
            if (!keepsOnDeath(curio.stack())) continue;
            // Сначала снимок, потом снятие: Curios мог бы очистить стек на месте,
            // и сериализовать было бы уже нечего.
            CompoundTag tag = serialize(player, null, curio.slot(), curio.index(), curio.stack());
            if (!CuriosCompat.setCurio(player, curio.slot(), curio.index(), ItemStack.EMPTY)) continue;
            entries.add(tag);
        }
        if (entries.isEmpty()) return;

        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        // Повторная смерть без респавна не должна затирать уже отложенное.
        ListTag previous = persisted.getList(STORE, Tag.TAG_COMPOUND);
        for (int i = 0; i < previous.size(); i++) {
            entries.add(previous.getCompound(i).copy());
        }
        persisted.put(STORE, entries);
        // getCompound отдаёт новый тег, если вложенного ещё не было, — кладём обратно.
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) restore(player);
    }

    /** Выход с экрана смерти: снаряжение ждёт в NBT и вернётся при входе. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) restore(player);
    }

    /**
     * Возвращает отложенное снаряжение на прежние места и очищает хранилище.
     * Запись снимается до выдачи предметов: повторный вызов не должен уметь
     * вернуть те же стеки второй раз.
     */
    private static void restore(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(STORE, Tag.TAG_LIST)) return;

        ListTag entries = persisted.getList(STORE, Tag.TAG_COMPOUND).copy();
        persisted.remove(STORE);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);

        for (int i = 0; i < entries.size(); i++) {
            CompoundTag tag = entries.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(player.registryAccess(), tag.getCompound(STACK));
            if (stack.isEmpty()) continue; // предмет удалён из реестра — возвращать нечего

            if (tag.contains(ARMOR_SLOT)) {
                EquipmentSlot slot = armorSlot(tag.getString(ARMOR_SLOT));
                if (slot != null && player.getItemBySlot(slot).isEmpty()) {
                    player.setItemSlot(slot, stack);
                    continue;
                }
            } else if (CuriosCompat.setCurio(player, tag.getString(CURIO_SLOT),
                    tag.getInt(CURIO_INDEX), stack)) {
                continue;
            }

            // Место занято или Curios недоступен — снаряжение хотя бы остаётся у игрока.
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
    }

    /** Сериализует позицию: адрес слота плюс стек со всеми компонентами. */
    private static CompoundTag serialize(ServerPlayer player, EquipmentSlot armorSlot,
                                        String curioSlot, int curioIndex, ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        if (armorSlot != null) {
            tag.putString(ARMOR_SLOT, armorSlot.getSerializedName());
        } else {
            tag.putString(CURIO_SLOT, curioSlot);
            tag.putInt(CURIO_INDEX, curioIndex);
        }
        // save сохраняет и содержимое (инвентарь рюкзака, оружие в кобуре), и чары.
        tag.put(STACK, stack.save(player.registryAccess()));
        return tag;
    }

    /** Слот по имени; {@code null}, если имя незнакомо (данные другой версии). */
    private static EquipmentSlot armorSlot(String name) {
        try {
            return EquipmentSlot.byName(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Есть ли на стеке «связь души». */
    private static boolean isSoulBound(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && ModEnchantments.level(stack, ModEnchantments.SOUL_BOUND) > 0;
    }

    /**
     * Должен ли предмет пережить смерть: есть «связь души» и нет «Исчезновения».
     * Проклятие проверяется ровно тем же компонентом, что и в
     * {@code Player#destroyVanishingCursedItems}, иначе мы бы «спасали» предмет,
     * который ваниль уничтожает намеренно.
     */
    private static boolean keepsOnDeath(ItemStack stack) {
        return isSoulBound(stack)
                && !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP);
    }

    private SoulBoundHandler() {}
}

