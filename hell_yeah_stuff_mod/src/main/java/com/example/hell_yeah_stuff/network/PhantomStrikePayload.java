package com.example.hell_yeah_stuff.network;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Клиент -> сервер: «нажал бинд фантомной руки на цели».
 *
 * {@code targetId} — id сущности из прицела на клиенте; сервер валидирует
 * зачарование, кулдаун, дальность и живость цели сам
 * (см. {@link com.example.hell_yeah_stuff.event.PhantomStrikeHandler#tryServerPhantomStrike}).
 */
public record PhantomStrikePayload(int targetId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PhantomStrikePayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "phantom_strike"));

    public static final StreamCodec<ByteBuf, PhantomStrikePayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, PhantomStrikePayload::targetId, PhantomStrikePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
