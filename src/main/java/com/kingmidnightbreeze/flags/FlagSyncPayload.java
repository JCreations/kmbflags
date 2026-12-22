package com.kingmidnightbreeze.flags;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.LinkedHashMap;
import java.util.Map;

public record FlagSyncPayload(Map<String, byte[]> flags) implements CustomPacketPayload {
    public static final Type<FlagSyncPayload> TYPE = new Type<>(KmbFlagsMod.id("flag_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlagSyncPayload> STREAM_CODEC =
            StreamCodec.of(FlagSyncPayload::write, FlagSyncPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, FlagSyncPayload payload) {
        buf.writeVarInt(payload.flags.size());
        for (Map.Entry<String, byte[]> entry : payload.flags.entrySet()) {
            buf.writeUtf(entry.getKey(), 128);
            buf.writeByteArray(entry.getValue());
        }
    }

    private static FlagSyncPayload read(RegistryFriendlyByteBuf buf) {
        int count = buf.readVarInt();
        Map<String, byte[]> map = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            String key = buf.readUtf(128);
            byte[] bytes = buf.readByteArray(2 * 1024 * 1024);
            map.put(key, bytes);
        }
        return new FlagSyncPayload(map);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
