package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public class FlagBlockEntity extends BlockEntity {
    public static final String DEFAULT_FLAG_ID = "default";
    private String flagId = DEFAULT_FLAG_ID;
    private FlagSize flagSize = FlagSize.SMALL;
    private float hangOffset = 0.0f; // 0.0 for odd-length horizontal poles, +0.5 for even-length horizontal poles

    public FlagBlockEntity(BlockPos pos, BlockState state) {
        super(KmbFlagsMod.FLAG_BLOCK_ENTITY, pos, state);
    }

    public String getFlagId() {
        return flagId == null || flagId.isEmpty() ? DEFAULT_FLAG_ID : flagId;
    }

    public void setFlagId(String flagId) {
        String clean = (flagId == null || flagId.isEmpty()) ? DEFAULT_FLAG_ID : FlagImageManager.sanitizeId(flagId);
        if (clean.isEmpty()) {
            clean = DEFAULT_FLAG_ID;
        }
        this.flagId = clean;
        syncToClients();
    }

    public FlagSize getFlagSize() {
        return flagSize == null ? FlagSize.SMALL : flagSize;
    }

    public void setFlagSize(FlagSize size) {
        this.flagSize = size == null ? FlagSize.SMALL : size;
        syncToClients();
    }

    public float getHangOffset() {
        return hangOffset;
    }

    public void setHangOffset(float hangOffset) {
        this.hangOffset = hangOffset;
        syncToClients();
    }

    private void syncToClients() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("flag_id", getFlagId());
        output.putString("flag_size", getFlagSize().id);
        output.putFloat("hang_offset", hangOffset);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.flagId = input.getStringOr("flag_id", DEFAULT_FLAG_ID);
        this.flagSize = FlagSize.byId(input.getStringOr("flag_size", FlagSize.SMALL.id));
        this.hangOffset = input.getFloatOr("hang_offset", 0.0f);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
