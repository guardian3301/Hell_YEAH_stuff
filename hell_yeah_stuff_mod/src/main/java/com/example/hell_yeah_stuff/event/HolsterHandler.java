package com.example.hell_yeah_stuff.event;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.compat.CuriosCompat;
import com.example.hell_yeah_stuff.item.TacticalHolsterItem;
import com.example.hell_yeah_stuff.network.HolsterSyncPayload;
import com.example.hell_yeah_stuff.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Серверная логика тактической кобуры.
 *
 * <p>Свап по бинду (пакет {@link com.example.hell_yeah_stuff.network.HolsterPayload}):
 * кобура пуста + рука валидна — положить; кобура занята + рука пуста — достать;
 * обе заняты — поменять местами. Вне слота ремня кобура не работает.
 *
 * <p>Точки синка (см. {@link com.example.hell_yeah_stuff.network.HolsterSyncPayload}):
 * вход/респавн/смена измерения — владельцу и наблюдающим;
 * {@code StartTracking} — игроку, начавшему видеть владельца;
 * {@code PlayerTickEvent} — если состояние кобуры изменилось в обход бинда.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class HolsterHandler {

    /**
     * Как часто (в тиках) сверять «надета ли кобура и что в ней» — раз в 2 секунды.
     * Пакет уходит только при реальном изменении, так что это не трафик,
     * а страховка от смены аксессуара в обход бинда.
     */
    private static final int SYNC_INTERVAL = 40;

    /** Последнее разосланное состояние по игрокам. */
    private static final Map<UUID, LastSync> LAST_SYNCED = new HashMap<>();

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) syncHolster(player);
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) syncHolster(player);
    }

    @SubscribeEvent
    static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) syncHolster(player);
    }

    @SubscribeEvent
    static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer tracker
                && event.getTarget() instanceof Player tracked) {
            tracker.connection.send(payloadFor(tracked));
        }
    }

    /**
     * Кобуру можно надеть или снять в любой момент — через GUI Curios, командой,
     * смертью. Отдельного события «аксессуар надет» мод не слушает, поэтому
     * состояние сверяется по таймеру: раз в {@link #SYNC_INTERVAL} тиков, и
     * только если оно реально изменилось. Дешёвая проверка (поиск в слоте пояса
     * и сравнение содержимого) вместо пакета на каждый тик.
     */
    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % SYNC_INTERVAL != 0) return;

        HolsterSyncPayload payload = payloadFor(player);
        LastSync previous = LAST_SYNCED.get(player.getUUID());
        if (previous != null && previous.worn == payload.worn()
                && ItemStack.matches(previous.holstered, payload.holstered())) {
            return;
        }
        // syncHolster сам запоминает отправленное — второй записи здесь не нужно.
        syncHolster(player);
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_SYNCED.remove(event.getEntity().getUUID());
    }

    /** Кобура в слоте пояса (EMPTY, если не надета). Один поиск на все проверки. */
    private static ItemStack wornHolster(Player player) {
        return CuriosCompat.findCurioInSlot(player, CuriosCompat.BELT_SLOT,
                ModItems.TACTICAL_HOLSTER.get());
    }

    /** Надета ли кобура в слот ремня. */
    public static boolean isWorn(Player player) {
        return !wornHolster(player).isEmpty();
    }

    /** Что сейчас лежит в кобуре на поясе игрока (EMPTY, если кобуры нет). */
    public static ItemStack currentHolstered(Player player) {
        ItemStack holster = wornHolster(player);
        return holster.isEmpty() ? ItemStack.EMPTY : TacticalHolsterItem.getHolstered(holster);
    }

    /** Рассылает состояние кобуры игрока: владельцу и всем, кто его видит. */
    public static void syncHolster(ServerPlayer player) {
        HolsterSyncPayload payload = payloadFor(player);
        // Запоминаем отправленное, чтобы тик не прислал то же самое повторно.
        LAST_SYNCED.put(player.getUUID(), new LastSync(payload.worn(), payload.holstered().copy()));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
    }

    /**
     * Собирает пакет состояния одним поиском в слоте пояса: надетость и
     * содержимое берутся из одного и того же стека, поэтому не могут разойтись.
     */
    private static HolsterSyncPayload payloadFor(Player player) {
        ItemStack holster = wornHolster(player);
        boolean worn = !holster.isEmpty();
        ItemStack holstered = worn ? TacticalHolsterItem.getHolstered(holster) : ItemStack.EMPTY;
        return new HolsterSyncPayload(player.getUUID(), worn, holstered);
    }

    /** Последнее разосланное состояние — чтобы не спамить одинаковыми пакетами. */
    private record LastSync(boolean worn, ItemStack holstered) {}

    /** Обработка бинда кобуры: положить / достать / поменять. */
    public static void tryServerHolster(ServerPlayer player) {
        ItemStack holster = CuriosCompat.findCurioInSlot(player, CuriosCompat.BELT_SLOT,
                ModItems.TACTICAL_HOLSTER.get());
        if (holster.isEmpty()) return;

        ItemStack holstered = TacticalHolsterItem.getHolstered(holster);
        ItemStack mainHand = player.getMainHandItem();

        if (holstered.isEmpty()) {
            // Положить: рука должна держать валидный инструмент/оружие.
            if (mainHand.isEmpty() || !TacticalHolsterItem.isValidForHolster(mainHand)) return;
            TacticalHolsterItem.setHolstered(holster, mainHand);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        } else if (mainHand.isEmpty()) {
            // Достать.
            player.setItemInHand(InteractionHand.MAIN_HAND, holstered.copy());
            TacticalHolsterItem.setHolstered(holster, ItemStack.EMPTY);
        } else if (TacticalHolsterItem.isValidForHolster(mainHand)) {
            // Поменять: текущее из кобуры в руку, из руки — в кобуру.
            TacticalHolsterItem.setHolstered(holster, mainHand);
            player.setItemInHand(InteractionHand.MAIN_HAND, holstered.copy());
        } else {
            // В руке невалидный предмет — ничего не делаем.
            return;
        }
        syncHolster(player);
    }

    private HolsterHandler() {}
}
