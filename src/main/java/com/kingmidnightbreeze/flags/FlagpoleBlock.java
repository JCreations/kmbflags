package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class FlagpoleBlock extends Block {
    public enum PolePart implements StringRepresentable {
        SINGLE("single"),
        BOTTOM("bottom"),
        MIDDLE("middle"),
        TOP("top");

        private final String serializedName;

        PolePart(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }
    }

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final EnumProperty<PolePart> PART = EnumProperty.create("part", PolePart.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape SHAPE_Y = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);
    private static final VoxelShape SHAPE_X = Block.box(0.0, 6.0, 6.0, 16.0, 10.0, 10.0);
    private static final VoxelShape SHAPE_Z = Block.box(6.0, 6.0, 0.0, 10.0, 10.0, 16.0);

    public FlagpoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(AXIS, Direction.Axis.Y)
                .setValue(PART, PolePart.SINGLE)
                .setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, PART, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> SHAPE_X;
            case Z -> SHAPE_Z;
            case Y -> SHAPE_Y;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction.Axis axis = context.getClickedFace().getAxis();
        return computePartState(context.getLevel(), context.getClickedPos(), axis, false);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(state.getBlock()) && state.getValue(AXIS) == Direction.Axis.Y) {
            PoleColumnHelper.refreshColumn(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (state.getValue(AXIS) == Direction.Axis.Y) {
            PoleColumnHelper.refreshColumn(level, pos);
        }
    }

    @Override
    protected void neighborChanged(
            BlockState state,
            Level level,
            BlockPos pos,
            Block neighborBlock,
            @Nullable Orientation orientation,
            boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
        if (state.getValue(AXIS) == Direction.Axis.Y) {
            PoleColumnHelper.refreshColumn(level, pos);
        }
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess scheduledTickAccess,
            BlockPos pos,
            Direction direction,
            BlockPos neighborPos,
            BlockState neighborState,
            RandomSource random
    ) {
        Direction.Axis axis = state.getValue(AXIS);
        if (direction.getAxis() == axis) {
            return computePartState(level, pos, axis, axis == Direction.Axis.Y && state.getValue(LIT));
        }
        return state;
    }

    @Override
    protected InteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        if (!stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        Direction.Axis axis = state.getValue(AXIS);
        if (axis != Direction.Axis.Y) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (PoleColumnHelper.interactHorizontalPoleFlag(level, pos, axis, player)) {
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (PoleColumnHelper.cycleFlagHeight(level, pos, player)) {
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    private BlockState computePartState(LevelReader level, BlockPos pos, Direction.Axis axis, boolean keepLit) {
        if (axis == Direction.Axis.Y) {
            boolean hasAbove = PoleColumnHelper.isPoleColumnBlock(level.getBlockState(pos.above()));
            boolean hasBelow = PoleColumnHelper.isPoleColumnBlock(level.getBlockState(pos.below()));

            PolePart part;
            if (hasAbove && hasBelow) {
                part = PolePart.MIDDLE;
            } else if (hasAbove) {
                part = PolePart.BOTTOM;
            } else if (hasBelow) {
                part = PolePart.TOP;
            } else {
                part = PolePart.SINGLE;
            }
            boolean isTop = (part == PolePart.TOP || part == PolePart.SINGLE);
            return defaultBlockState()
                    .setValue(AXIS, Direction.Axis.Y)
                    .setValue(PART, part)
                    .setValue(LIT, isTop && keepLit);
        }

        // Horizontal pole: connects along its axis (X or Z)
        Direction posDir = (axis == Direction.Axis.X) ? Direction.EAST : Direction.SOUTH;
        Direction negDir = posDir.getOpposite();
        boolean hasPos = isHorizontalPole(level.getBlockState(pos.relative(posDir)), axis);
        boolean hasNeg = isHorizontalPole(level.getBlockState(pos.relative(negDir)), axis);

        PolePart part;
        if (hasPos && hasNeg) {
            part = PolePart.MIDDLE;
        } else if (hasPos) {
            // Free end is on the negative side
            part = PolePart.BOTTOM;
        } else if (hasNeg) {
            // Free end is on the positive side
            part = PolePart.TOP;
        } else {
            part = PolePart.SINGLE;
        }
        return defaultBlockState()
                .setValue(AXIS, axis)
                .setValue(PART, part)
                .setValue(LIT, false);
    }

    public static boolean isHorizontalPole(BlockState state, Direction.Axis axis) {
        return state.getBlock() instanceof FlagpoleBlock
                && state.getValue(AXIS) == axis
                && axis != Direction.Axis.Y;
    }
}
