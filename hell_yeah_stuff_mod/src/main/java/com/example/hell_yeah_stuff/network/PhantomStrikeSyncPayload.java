package com.example.hell_yeah_stuff.network;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Сервер -> клиент: оставшийся кулдаун фантомной руки в тиках.
 *
 * Уходит после каждой попытки активации (успешной или нет), чтобы маркер над
 * целью и состояние готовности на клиенте совпадали с сервером
 * (см. {@link com.example.hell_yeah_stuff.client.PhantomStrikeClient}).
 */
public record PhantomStrikeSyncPayload(int remainingTicks) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PhantomStrikeSyncPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "phantom_strike_sync"));

    public static final StreamCodec<ByteBuf, PhantomStrikeSyncPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, PhantomStrikeSyncPayload::remainingTicks, PhantomStrikeSyncPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
