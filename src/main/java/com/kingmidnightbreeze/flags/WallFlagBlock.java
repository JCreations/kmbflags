package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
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

public class WallFlagBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE_NORTH = Block.box(5.0, 3.0, 9.0, 11.0, 13.0, 16.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(5.0, 3.0, 0.0, 11.0, 13.0, 7.0);
    private static final VoxelShape SHAPE_EAST  = Block.box(0.0, 3.0, 5.0, 7.0, 13.0, 11.0);
    private static final VoxelShape SHAPE_WEST  = Block.box(9.0, 3.0, 5.0, 16.0, 13.0, 11.0);

    public WallFlagBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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
        return switch (state.getValue(FACING)) {
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal()
                ? clicked
                : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FlagBlockEntity be) {
            be.setFlagId(FlagBlockEntity.DEFAULT_FLAG_ID);
            be.setFlagSize(FlagSize.MEDIUM_3X5); // default to Medium residential size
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
        // Right-clicking with a Flag item applies that flag's design directly to this wall flag!
        if (stack.getItem() instanceof FlagItem flagItem) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FlagBlockEntity be) {
                String id = flagItem.getFlagId(stack);
                be.setFlagId(id);
                player.sendOverlayMessage(Component.literal("Wall flag set to: " + id));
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
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (level.getBlockEntity(pos) instanceof FlagBlockEntity be) {
            if (player.isShiftKeyDown()) {
                String next = FlagImageManager.getNextFlagId(be.getFlagId());
                be.setFlagId(next);
                player.sendOverlayMessage(Component.literal("Wall flag set to: " + next));
            } else {
                // Cycle through 3 residential sizes: Small -> Medium -> Large -> Small
                FlagSize current = be.getFlagSize();
                FlagSize next;
                String label;
                if (current == FlagSize.SMALL) {
                    next = FlagSize.MEDIUM_3X5;
                    label = "Medium (1.5x1)";
                } else if (current == FlagSize.MEDIUM_3X5) {
                    next = FlagSize.LARGE_6X10;
                    label = "Large (2.25x1.5)";
                } else {
                    next = FlagSize.SMALL;
                    label = "Small (1x0.67)";
                }
                be.setFlagSize(next);
                player.sendOverlayMessage(Component.literal("Wall flag size: " + label));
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
