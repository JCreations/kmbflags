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

public class DeskFlagBlockEntity extends BlockEntity {
    private String leftFlagId = "";
    private String rightFlagId = "";

    public DeskFlagBlockEntity(BlockPos pos, BlockState state) {
        super(KmbFlagsMod.DESK_FLAG_BLOCK_ENTITY, pos, state);
    }

    public String getLeftFlagId() {
        return leftFlagId == null ? "" : leftFlagId;
    }

    public String getRightFlagId() {
        return rightFlagId == null ? "" : rightFlagId;
    }

    public void setFlags(String left, String right) {
        this.leftFlagId = sanitizeOrEmpty(left);
        this.rightFlagId = sanitizeOrEmpty(right);
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private static String sanitizeOrEmpty(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return FlagImageManager.sanitizeId(raw);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("left_flag", getLeftFlagId());
        output.putString("right_flag", getRightFlagId());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.leftFlagId = input.getStringOr("left_flag", "");
        this.rightFlagId = input.getStringOr("right_flag", "");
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
