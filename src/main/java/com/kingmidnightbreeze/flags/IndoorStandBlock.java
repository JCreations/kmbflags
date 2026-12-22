package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class IndoorStandBlock extends Block {
    public static final BooleanProperty HAS_FLAG = BooleanProperty.create("has_flag");

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(3.5, 0.0, 3.5, 12.5, 2.5, 12.5),
            Block.box(7.0, 2.5, 7.0, 9.0, 16.0, 9.0)
    );

    public IndoorStandBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HAS_FLAG, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_FLAG);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState above = context.getLevel().getBlockState(context.getClickedPos().above());
        boolean hasFlag = above.getBlock() instanceof FlagBlock
                && above.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.STAND;
        return defaultBlockState().setValue(HAS_FLAG, hasFlag);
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
        if (direction == Direction.UP) {
            boolean hasFlag = neighborState.getBlock() instanceof FlagBlock
                    && neighborState.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.STAND;
            return state.setValue(HAS_FLAG, hasFlag);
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
        BlockPos abovePos = pos.above();
        BlockState above = level.getBlockState(abovePos);
        if (above.getBlock() instanceof FlagBlock && above.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.STAND) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown() && level.getBlockEntity(abovePos) instanceof FlagBlockEntity be) {
                String next = FlagImageManager.getNextFlagId(be.getFlagId());
                be.setFlagId(next);
                player.sendOverlayMessage(Component.literal("Flag set to: " + next));
            } else {
                Direction rotated = above.getValue(FlagBlock.FACING).getClockWise();
                level.setBlock(abovePos, above.setValue(FlagBlock.FACING, rotated), Block.UPDATE_ALL);
                player.sendOverlayMessage(Component.literal("Stand flag rotated: " + rotated.getName()));
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }
}
