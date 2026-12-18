package com.example.hell_yeah_stuff.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record HookSlideStopPayload(int entityId) implements CustomPacketPayload {
    public static final Type<HookSlideStopPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("hell_yeah_stuff", "hook_slide_stop"));
    public static final StreamCodec<ByteBuf, HookSlideStopPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HookSlideStopPayload::entityId, HookSlideStopPayload::new);
    @Override public Type<HookSlideStopPayload> type() { return TYPE; }
}