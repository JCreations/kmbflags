package com.kingmidnightbreeze.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class FlagItem extends BlockItem {
    public static final String NBT_FLAG_ID = "kmb_flag_id";
    public static final String NBT_FLAG_SIZE = "kmb_flag_size";
    public static java.util.function.Consumer<String> CLIENT_OPEN_DESIGNER = name -> {};
    private final String defaultFlagId;

    public FlagItem(Block block, Properties properties, String defaultFlagId) {
        super(block, properties);
        this.defaultFlagId = defaultFlagId;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Right-clicking in the air with Custom Flag opens the in-game Flag Designer!
        if (stack.is(KmbFlagsMod.CUSTOM_FLAG_ITEM)) {
            if (level.isClientSide()) {
                CLIENT_OPEN_DESIGNER.accept("my_flag");
            }
            return InteractionResult.SUCCESS;
        }
        return super.use(level, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        BlockState clickedState = level.getBlockState(clickedPos);

        // Placing a flag onto an Indoor Flag Stand: mounts draped ceremonial flag on top of the stand!
        if (clickedState.getBlock() instanceof IndoorStandBlock) {
            BlockPos targetPos = clickedPos.above();
            if (!level.getBlockState(targetPos).canBeReplaced()) {
                Player player = context.getPlayer();
                if (!level.isClientSide() && player != null) {
                    player.sendOverlayMessage(Component.literal("Space above the indoor stand is blocked"));
                }
                return InteractionResult.FAIL;
            }
            Direction flagFacing = context.getHorizontalDirection().getOpposite();
            if (!level.isClientSide()) {
                BlockState placed = KmbFlagsMod.FLAG_BLOCK.defaultBlockState()
                        .setValue(FlagBlock.FACING, flagFacing)
                        .setValue(FlagBlock.MODE, FlagBlock.FlagMode.STAND)
                        .setValue(FlagBlock.TOP, false)
                        .setValue(FlagBlock.LIT, false);
                level.setBlock(targetPos, placed, Block.UPDATE_ALL);
                level.setBlock(clickedPos, clickedState.setValue(IndoorStandBlock.HAS_FLAG, true), Block.UPDATE_ALL);

                ItemStack stack = context.getItemInHand();
                if (level.getBlockEntity(targetPos) instanceof FlagBlockEntity be) {
                    be.setFlagId(getFlagId(stack));
                    be.setFlagSize(FlagSize.SMALL);
                    be.setHangOffset(0.0f);
                }

                Player player = context.getPlayer();
                if (player != null && !player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }

        // Hanging a flag from a horizontal flagpole: automatically center it on the entire horizontal pole-set!
        if (clickedState.getBlock() instanceof FlagpoleBlock) {
            Direction.Axis axis = clickedState.getValue(FlagpoleBlock.AXIS);
            if (axis == Direction.Axis.X || axis == Direction.Axis.Z) {
                int[] bounds = PoleColumnHelper.findHorizontalPoleBounds(level, clickedPos, axis);
                int minCoord = bounds[0];
                int maxCoord = bounds[1];
                int midBlockCoord = Math.floorDiv(minCoord + maxCoord, 2);
                // Even-length pole sets have their exact center halfway between midBlockCoord and midBlockCoord + 1
                float hangOffset = (((minCoord + maxCoord) & 1) != 0) ? 0.5f : 0.0f;

                BlockPos midPolePos = (axis == Direction.Axis.X)
                        ? new BlockPos(midBlockCoord, clickedPos.getY(), clickedPos.getZ())
                        : new BlockPos(clickedPos.getX(), clickedPos.getY(), midBlockCoord);
                BlockPos targetPos = midPolePos.below();

                if (!level.getBlockState(targetPos).canBeReplaced()) {
                    Player player = context.getPlayer();
                    if (!level.isClientSide() && player != null) {
                        player.sendOverlayMessage(Component.literal("Space below the center of the pole is blocked"));
                    }
                    return InteractionResult.FAIL;
                }

                // Face perpendicular to the horizontal pole, toward the player
                Direction playerFacing = context.getHorizontalDirection().getOpposite();
                Direction flagFacing;
                if (axis == Direction.Axis.X) {
                    flagFacing = (playerFacing == Direction.NORTH || playerFacing == Direction.SOUTH)
                            ? playerFacing : Direction.SOUTH;
                } else {
                    flagFacing = (playerFacing == Direction.EAST || playerFacing == Direction.WEST)
                            ? playerFacing : Direction.EAST;
                }

                if (!level.isClientSide()) {
                    BlockState placed = KmbFlagsMod.FLAG_BLOCK.defaultBlockState()
                            .setValue(FlagBlock.FACING, flagFacing)
                            .setValue(FlagBlock.MODE, FlagBlock.FlagMode.HANGING)
                            .setValue(FlagBlock.TOP, false)
                            .setValue(FlagBlock.LIT, false);
                    level.setBlock(targetPos, placed, Block.UPDATE_ALL);

                    ItemStack stack = context.getItemInHand();
                    if (level.getBlockEntity(targetPos) instanceof FlagBlockEntity be) {
                        be.setFlagId(getFlagId(stack));
                        be.setFlagSize(getFlagSize(stack));
                        be.setHangOffset(hangOffset);
                    }

                    Player player = context.getPlayer();
                    if (player != null && !player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
                return InteractionResult.SUCCESS;
            }
        }

        return super.useOn(context);
    }

    public String getFlagId(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            String id = tag.getStringOr(NBT_FLAG_ID, "");
            if (!id.isEmpty()) {
                return id;
            }
        }
        return defaultFlagId;
    }

    public FlagSize getFlagSize(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            String size = tag.getStringOr(NBT_FLAG_SIZE, "");
            if (!size.isEmpty()) {
                return FlagSize.byId(size);
            }
        }
        return FlagSize.SMALL;
    }

    public static ItemStack createForFlag(String flagId) {
        return createForFlag(flagId, FlagSize.SMALL);
    }

    public static ItemStack createForFlag(String flagId, FlagSize size) {
        String clean = FlagImageManager.sanitizeId(flagId);
        if (clean.isEmpty()) {
            clean = FlagBlockEntity.DEFAULT_FLAG_ID;
        }
        FlagSize resolvedSize = size == null ? FlagSize.SMALL : size;
        if (FlagBlockEntity.DEFAULT_FLAG_ID.equals(clean) && resolvedSize == FlagSize.SMALL) {
            return new ItemStack(KmbFlagsMod.CUSTOM_FLAG_ITEM);
        }
        ItemStack stack = new ItemStack(KmbFlagsMod.CUSTOM_FLAG_ITEM);
        CompoundTag tag = new CompoundTag();
        tag.putString(NBT_FLAG_ID, clean);
        tag.putString(NBT_FLAG_SIZE, resolvedSize.id);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        String sizeSuffix = resolvedSize == FlagSize.SMALL ? "" : " (" + resolvedSize.displayName + ")";
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Flag: " + formatDisplayName(clean) + sizeSuffix));
        return stack;
    }

    private static String formatDisplayName(String id) {
        String[] parts = id.split("[_\\-]+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.isEmpty() ? id : sb.toString();
    }
}
