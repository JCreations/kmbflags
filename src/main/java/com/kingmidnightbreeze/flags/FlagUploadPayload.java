package com.kingmidnightbreeze.flags;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record FlagUploadPayload(String flagId, byte[] pngBytes) implements CustomPacketPayload {
    public static final Type<FlagUploadPayload> TYPE = new Type<>(KmbFlagsMod.id("flag_upload"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlagUploadPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeUtf(payload.flagId, 64);
                        buf.writeByteArray(payload.pngBytes);
                    },
                    buf -> new FlagUploadPayload(buf.readUtf(64), buf.readByteArray(512 * 1024))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
