package com.kingmidnightbreeze.flags;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record WindSyncPayload(int directionOrdinal, float windSpeed) implements CustomPacketPayload {
    public static final Type<WindSyncPayload> TYPE = new Type<>(KmbFlagsMod.id("wind_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WindSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.directionOrdinal);
                        buf.writeFloat(payload.windSpeed);
                    },
                    buf -> new WindSyncPayload(buf.readVarInt(), buf.readFloat())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
