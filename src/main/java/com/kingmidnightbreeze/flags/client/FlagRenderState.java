package com.kingmidnightbreeze.flags.client;

import com.kingmidnightbreeze.flags.FlagBlock;
import com.kingmidnightbreeze.flags.FlagSize;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

public class FlagRenderState extends BlockEntityRenderState {
    public String flagId = "default";
    public FlagSize flagSize = FlagSize.SMALL;
    public Direction facing = Direction.NORTH;
    public FlagBlock.FlagMode mode = FlagBlock.FlagMode.POLE;
    public boolean isWallFlag = false;
    public float hangOffset = 0.0f;
    public float time = 0.0f;
    public float posPhase = 0.0f;
}
