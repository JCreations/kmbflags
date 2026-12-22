package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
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

public class FlagBlock extends Block implements EntityBlock {
    public enum FlagMode implements StringRepresentable {
        POLE("pole"),
        HANGING("hanging"),
        STAND("stand");

        private final String serializedName;

        FlagMode(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }
    }

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<FlagMode> MODE = EnumProperty.create("mode", FlagMode.class);
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape POLE_SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);
    private static final VoxelShape STAND_SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);
    private static final VoxelShape HANGING_NS = Block.box(0.0, 0.0, 5.0, 16.0, 16.0, 11.0);
    private static final VoxelShape HANGING_NS_SHIFTED = Block.box(8.0, 0.0, 5.0, 24.0, 16.0, 11.0);
    private static final VoxelShape HANGING_EW = Block.box(5.0, 0.0, 0.0, 11.0, 16.0, 16.0);
    private static final VoxelShape HANGING_EW_SHIFTED = Block.box(5.0, 0.0, 8.0, 11.0, 16.0, 24.0);

    public FlagBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(MODE, FlagMode.POLE)
                .setValue(TOP, true)
                .setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MODE, TOP, LIT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(MODE)) {
            case HANGING -> {
                Direction facing = state.getValue(FACING);
                boolean shifted = level.getBlockEntity(pos) instanceof FlagBlockEntity be && be.getHangOffset() > 0.25f;
                if (facing == Direction.NORTH || facing == Direction.SOUTH) {
                    yield shifted ? HANGING_NS_SHIFTED : HANGING_NS;
                }
                yield shifted ? HANGING_EW_SHIFTED : HANGING_EW;
            }
            case STAND -> STAND_SHAPE;
            case POLE -> POLE_SHAPE;
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        FlagMode mode = state.getValue(MODE);
        if (mode == FlagMode.HANGING) {
            BlockState above = level.getBlockState(pos.above());
            return above.getBlock() instanceof FlagpoleBlock
                    && above.getValue(FlagpoleBlock.AXIS) != Direction.Axis.Y;
        }
        if (mode == FlagMode.STAND) {
            return level.getBlockState(pos.below()).getBlock() instanceof IndoorStandBlock;
        }
        return true;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        boolean isTop = !PoleColumnHelper.isPoleColumnBlock(context.getLevel().getBlockState(pos.above()));
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(MODE, FlagMode.POLE)
                .setValue(TOP, isTop)
                .setValue(LIT, false);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(state.getBlock()) && state.getValue(MODE) == FlagMode.POLE) {
            PoleColumnHelper.refreshColumn(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (state.getValue(MODE) == FlagMode.POLE) {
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
        if (state.getValue(MODE) == FlagMode.POLE) {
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
        FlagMode mode = state.getValue(MODE);
        if (mode == FlagMode.HANGING && direction == Direction.UP) {
            return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
        }
        if (mode == FlagMode.STAND && direction == Direction.DOWN) {
            return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
        }
        if (mode == FlagMode.POLE && direction == Direction.UP) {
            boolean isTop = !PoleColumnHelper.isPoleColumnBlock(neighborState);
            return state.setValue(TOP, isTop).setValue(LIT, isTop && state.getValue(LIT));
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FlagBlockEntity be) {
            if (stack.getItem() instanceof FlagItem flagItem) {
                be.setFlagId(flagItem.getFlagId(stack));
                be.setFlagSize(flagItem.getFlagSize(stack));
            }
        }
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
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (level.getBlockEntity(pos) instanceof FlagBlockEntity be) {
            if (player.isShiftKeyDown()) {
                String next = FlagImageManager.getNextFlagId(be.getFlagId());
                be.setFlagId(next);
                player.sendOverlayMessage(Component.literal("Flag set to: " + next));
            } else if (state.getValue(MODE) == FlagMode.STAND) {
                Direction rotated = state.getValue(FACING).getClockWise();
                level.setBlock(pos, state.setValue(FACING, rotated), Block.UPDATE_ALL);
                player.sendOverlayMessage(Component.literal("Stand flag rotated: " + rotated.getName()));
            } else {
                FlagSize nextSize = be.getFlagSize().next();
                be.setFlagSize(nextSize);
                player.sendOverlayMessage(Component.literal("Flag size: " + nextSize.displayName));
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlagBlockEntity(pos, state);
    }
}
