package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class DeskFlagBlock extends Block implements EntityBlock {
    @FunctionalInterface
    public interface DeskUiOpener {
        void open(BlockPos pos, boolean isDouble, String leftFlagId, String rightFlagId);
    }

    public static DeskUiOpener CLIENT_OPEN_DESK_UI = (pos, isDouble, left, right) -> {};

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SINGLE_SHAPE = Block.box(4.5, 0.0, 4.5, 11.5, 11.0, 11.5);
    private static final VoxelShape DOUBLE_SHAPE_NS = Block.box(2.5, 0.0, 4.5, 13.5, 11.0, 11.5);
    private static final VoxelShape DOUBLE_SHAPE_EW = Block.box(4.5, 0.0, 2.5, 11.5, 11.0, 13.5);

    private final boolean isDouble;

    public DeskFlagBlock(Properties properties, boolean isDouble) {
        super(properties);
        this.isDouble = isDouble;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    public boolean isDouble() {
        return isDouble;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!isDouble) {
            return SINGLE_SHAPE;
        }
        Direction f = state.getValue(FACING);
        return (f == Direction.NORTH || f == Direction.SOUTH) ? DOUBLE_SHAPE_NS : DOUBLE_SHAPE_EW;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
        // Quick-place a held Flag item directly into the desk holder
        if (stack.getItem() instanceof FlagItem flagItem) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DeskFlagBlockEntity be) {
                String id = flagItem.getFlagId(stack);
                if (!isDouble) {
                    be.setFlags(id, "");
                    player.sendOverlayMessage(Component.literal("Desk flag set to: " + id));
                } else if (be.getLeftFlagId().isEmpty()) {
                    be.setFlags(id, be.getRightFlagId());
                    player.sendOverlayMessage(Component.literal("Left desk flag set to: " + id));
                } else if (be.getRightFlagId().isEmpty()) {
                    be.setFlags(be.getLeftFlagId(), id);
                    player.sendOverlayMessage(Component.literal("Right desk flag set to: " + id));
                } else {
                    be.setFlags(id, be.getRightFlagId());
                    player.sendOverlayMessage(Component.literal("Left desk flag updated to: " + id));
                }
            }
            return InteractionResult.SUCCESS;
        }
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

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                Direction rotated = state.getValue(FACING).getClockWise();
                level.setBlock(pos, state.setValue(FACING, rotated), Block.UPDATE_ALL);
                player.sendOverlayMessage(Component.literal("Desk stand rotated: " + rotated.getName()));
            }
            return InteractionResult.SUCCESS;
        }

        if (level.isClientSide() && level.getBlockEntity(pos) instanceof DeskFlagBlockEntity be) {
            CLIENT_OPEN_DESK_UI.open(pos, isDouble, be.getLeftFlagId(), be.getRightFlagId());
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeskFlagBlockEntity(pos, state);
    }
}
