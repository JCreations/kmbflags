package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class PoleColumnHelper {
    private static final int MAX_SCAN = 64;
    private static final ThreadLocal<Boolean> REFRESHING = ThreadLocal.withInitial(() -> false);

    private PoleColumnHelper() {}

    public static boolean isPoleColumnBlock(BlockState state) {
        if (state.getBlock() instanceof FlagpoleBlock) {
            return state.getValue(FlagpoleBlock.AXIS) == Direction.Axis.Y;
        }
        return state.getBlock() instanceof FlagBlock
                && state.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.POLE;
    }

    public static BlockPos findBottom(LevelReader level, BlockPos start) {
        BlockPos cur = start;
        for (int i = 0; i < MAX_SCAN; i++) {
            BlockPos below = cur.below();
            if (!isPoleColumnBlock(level.getBlockState(below))) {
                break;
            }
            cur = below;
        }
        return cur;
    }

    public static BlockPos findTop(LevelReader level, BlockPos start) {
        BlockPos cur = start;
        for (int i = 0; i < MAX_SCAN; i++) {
            BlockPos above = cur.above();
            if (!isPoleColumnBlock(level.getBlockState(above))) {
                break;
            }
            cur = above;
        }
        return cur;
    }

    /**
     * Scans a contiguous horizontal flagpole set along the given axis (X or Z)
     * and returns {minCoord, maxCoord} along that axis.
     */
    public static int[] findHorizontalPoleBounds(LevelReader level, BlockPos start, Direction.Axis axis) {
        Direction posDir = (axis == Direction.Axis.X) ? Direction.EAST : Direction.SOUTH;
        Direction negDir = posDir.getOpposite();

        BlockPos minPos = start;
        for (int i = 0; i < MAX_SCAN; i++) {
            BlockPos next = minPos.relative(negDir);
            if (!FlagpoleBlock.isHorizontalPole(level.getBlockState(next), axis)) {
                break;
            }
            minPos = next;
        }

        BlockPos maxPos = start;
        for (int i = 0; i < MAX_SCAN; i++) {
            BlockPos next = maxPos.relative(posDir);
            if (!FlagpoleBlock.isHorizontalPole(level.getBlockState(next), axis)) {
                break;
            }
            maxPos = next;
        }

        int minCoord = (axis == Direction.Axis.X) ? minPos.getX() : minPos.getZ();
        int maxCoord = (axis == Direction.Axis.X) ? maxPos.getX() : maxPos.getZ();
        return new int[]{minCoord, maxCoord};
    }

    public static boolean interactHorizontalPoleFlag(Level level, BlockPos clickedPolePos, Direction.Axis axis, Player player) {
        if (level.isClientSide()) {
            return true;
        }
        int[] bounds = findHorizontalPoleBounds(level, clickedPolePos, axis);
        int minCoord = bounds[0];
        int maxCoord = bounds[1];

        // Scan underneath every block of the horizontal pole-set to find its hanging flag
        for (int c = minCoord; c <= maxCoord; c++) {
            BlockPos poleP = (axis == Direction.Axis.X)
                    ? new BlockPos(c, clickedPolePos.getY(), clickedPolePos.getZ())
                    : new BlockPos(clickedPolePos.getX(), clickedPolePos.getY(), c);
            BlockPos below = poleP.below();
            BlockState s = level.getBlockState(below);
            if (s.getBlock() instanceof FlagBlock && s.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.HANGING
                    && level.getBlockEntity(below) instanceof FlagBlockEntity be) {
                if (player.isShiftKeyDown()) {
                    String next = FlagImageManager.getNextFlagId(be.getFlagId());
                    be.setFlagId(next);
                    player.sendOverlayMessage(Component.literal("Flag set to: " + next));
                } else {
                    FlagSize nextSize = be.getFlagSize().next();
                    be.setFlagSize(nextSize);
                    player.sendOverlayMessage(Component.literal("Flag size: " + nextSize.displayName));
                }
                return true;
            }
        }
        return false;
    }

    public static void refreshColumn(Level level, BlockPos anyPosInColumn) {
        if (level.isClientSide() || REFRESHING.get()) {
            return;
        }
        REFRESHING.set(true);
        try {
            refreshColumnInternal(level, anyPosInColumn);
        } finally {
            REFRESHING.set(false);
        }
    }

    private static void refreshColumnInternal(Level level, BlockPos anchor) {
        if (!isPoleColumnBlock(level.getBlockState(anchor))) {
            if (isPoleColumnBlock(level.getBlockState(anchor.below()))) {
                refreshColumnInternal(level, anchor.below());
            }
            if (isPoleColumnBlock(level.getBlockState(anchor.above()))) {
                refreshColumnInternal(level, anchor.above());
            }
            return;
        }

        BlockPos bottom = findBottom(level, anchor);
        BlockPos top = findTop(level, anchor);

        // Strictly redstone-powered only
        boolean powered = false;
        for (int y = bottom.getY(); y <= top.getY(); y++) {
            BlockPos p = new BlockPos(bottom.getX(), y, bottom.getZ());
            if (level.hasNeighborSignal(p)) {
                powered = true;
                break;
            }
        }

        for (int y = bottom.getY(); y <= top.getY(); y++) {
            BlockPos p = new BlockPos(bottom.getX(), y, bottom.getZ());
            BlockState state = level.getBlockState(p);
            boolean isTop = (y == top.getY());
            boolean isBottom = (y == bottom.getY());
            boolean lit = powered && isTop;

            BlockState updated = state;
            if (state.getBlock() instanceof FlagpoleBlock && state.getValue(FlagpoleBlock.AXIS) == Direction.Axis.Y) {
                FlagpoleBlock.PolePart part;
                if (isTop && isBottom) {
                    part = FlagpoleBlock.PolePart.SINGLE;
                } else if (isBottom) {
                    part = FlagpoleBlock.PolePart.BOTTOM;
                } else if (isTop) {
                    part = FlagpoleBlock.PolePart.TOP;
                } else {
                    part = FlagpoleBlock.PolePart.MIDDLE;
                }
                updated = state
                        .setValue(FlagpoleBlock.PART, part)
                        .setValue(FlagpoleBlock.LIT, lit);
            } else if (state.getBlock() instanceof FlagBlock && state.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.POLE) {
                updated = state
                        .setValue(FlagBlock.TOP, isTop)
                        .setValue(FlagBlock.LIT, lit);
            }

            if (updated != state) {
                level.setBlock(p, updated, Block.UPDATE_ALL);
            }
        }
    }

    public static boolean cycleFlagHeight(Level level, BlockPos clickedPos, Player player) {
        if (level.isClientSide()) {
            return true;
        }

        BlockPos bottom = findBottom(level, clickedPos);
        BlockPos top = findTop(level, clickedPos);
        if (top.getY() <= bottom.getY()) {
            return false;
        }

        // 1. Search directly inside the vertical pole column
        BlockPos flagPos = null;
        Direction sideOffset = null;
        for (int y = top.getY(); y >= bottom.getY(); y--) {
            BlockPos p = new BlockPos(bottom.getX(), y, bottom.getZ());
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof FlagBlock && s.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.POLE) {
                flagPos = p;
                break;
            }
        }

        // 2. Also check non-hanging flags placed directly beside the vertical pole column
        if (flagPos == null) {
            outer:
            for (int y = top.getY(); y >= bottom.getY(); y--) {
                BlockPos poleP = new BlockPos(bottom.getX(), y, bottom.getZ());
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos adj = poleP.relative(dir);
                    BlockState s = level.getBlockState(adj);
                    if (s.getBlock() instanceof FlagBlock && s.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.POLE) {
                        flagPos = adj;
                        sideOffset = dir;
                        break outer;
                    }
                }
            }
        }

        if (flagPos == null) {
            return false;
        }

        BlockState flagState = level.getBlockState(flagPos);
        Direction facing = flagState.getValue(FlagBlock.FACING);
        String flagId = FlagBlockEntity.DEFAULT_FLAG_ID;
        FlagSize flagSize = FlagSize.SMALL;
        if (level.getBlockEntity(flagPos) instanceof FlagBlockEntity be) {
            flagId = be.getFlagId();
            flagSize = be.getFlagSize();
        }

        int minY = bottom.getY() + 1;
        if (minY >= top.getY()) {
            player.sendOverlayMessage(Component.literal("Stack at least 3 blocks tall to lower/raise this flag"));
            return true;
        }

        int currentY = flagPos.getY();
        int targetY = (currentY >= top.getY()) ? minY : Math.min(top.getY(), currentY + 1);
        if (targetY == currentY) {
            return false;
        }

        BlockPos targetPos = sideOffset == null
                ? new BlockPos(bottom.getX(), targetY, bottom.getZ())
                : new BlockPos(bottom.getX(), targetY, bottom.getZ()).relative(sideOffset);

        if (sideOffset != null) {
            if (!level.getBlockState(targetPos).isAir()) {
                player.sendOverlayMessage(Component.literal("Blocked at target height"));
                return true;
            }
            level.setBlock(flagPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(
                    targetPos,
                    KmbFlagsMod.FLAG_BLOCK.defaultBlockState()
                            .setValue(FlagBlock.FACING, facing)
                            .setValue(FlagBlock.MODE, FlagBlock.FlagMode.POLE)
                            .setValue(FlagBlock.TOP, true)
                            .setValue(FlagBlock.LIT, false),
                    Block.UPDATE_ALL
            );
        } else {
            level.setBlock(flagPos, KmbFlagsMod.FLAGPOLE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(
                    targetPos,
                    KmbFlagsMod.FLAG_BLOCK.defaultBlockState()
                            .setValue(FlagBlock.FACING, facing)
                            .setValue(FlagBlock.MODE, FlagBlock.FlagMode.POLE)
                            .setValue(FlagBlock.TOP, targetY == top.getY())
                            .setValue(FlagBlock.LIT, false),
                    Block.UPDATE_ALL
            );
        }

        if (level.getBlockEntity(targetPos) instanceof FlagBlockEntity newBe) {
            newBe.setFlagId(flagId);
            newBe.setFlagSize(flagSize);
        }

        refreshColumn(level, bottom);

        int stepsTotal = (top.getY() - minY) + 1;
        int currentStep = (targetY - minY) + 1;
        if (targetY == minY) {
            player.sendOverlayMessage(Component.literal("Flag lowered (" + currentStep + "/" + stepsTotal + ")"));
        } else if (targetY == top.getY()) {
            player.sendOverlayMessage(Component.literal("Flag at full mast (" + currentStep + "/" + stepsTotal + ")"));
        } else {
            player.sendOverlayMessage(Component.literal("Flag raised (" + currentStep + "/" + stepsTotal + ")"));
        }
        return true;
    }
}
