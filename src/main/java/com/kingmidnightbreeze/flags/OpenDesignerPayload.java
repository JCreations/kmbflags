package com.kingmidnightbreeze.flags;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenDesignerPayload(String initialName) implements CustomPacketPayload {
    public static final Type<OpenDesignerPayload> TYPE = new Type<>(KmbFlagsMod.id("open_designer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenDesignerPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeUtf(payload.initialName, 64),
                    buf -> new OpenDesignerPayload(buf.readUtf(64))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
