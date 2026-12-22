package com.kingmidnightbreeze.flags.client;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

public class DeskFlagRenderState extends BlockEntityRenderState {
    public Direction facing = Direction.SOUTH;
    public boolean isDouble = false;
    public String leftFlagId = "";
    public String rightFlagId = "";
    public float time = 0.0f;
    public float posPhase = 0.0f;
}
