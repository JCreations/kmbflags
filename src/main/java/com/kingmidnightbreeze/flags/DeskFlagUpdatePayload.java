package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DeskFlagUpdatePayload(BlockPos pos, String leftFlagId, String rightFlagId) implements CustomPacketPayload {
    public static final Type<DeskFlagUpdatePayload> TYPE = new Type<>(KmbFlagsMod.id("desk_flag_update"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DeskFlagUpdatePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeBlockPos(payload.pos);
                        buf.writeUtf(payload.leftFlagId, 64);
                        buf.writeUtf(payload.rightFlagId, 64);
                    },
                    buf -> new DeskFlagUpdatePayload(buf.readBlockPos(), buf.readUtf(64), buf.readUtf(64))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
