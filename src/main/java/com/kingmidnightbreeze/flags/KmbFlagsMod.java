package com.kingmidnightbreeze.flags;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class KmbFlagsMod implements ModInitializer {
    public static final String MOD_ID = "kmb_flags";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Block FLAGPOLE_BLOCK;
    public static Block INDOOR_STAND_BLOCK;
    public static Block WALL_FLAG_BLOCK;
    public static Block DESK_FLAG_BLOCK;
    public static Block DOUBLE_DESK_FLAG_BLOCK;
    public static Block FLAG_BLOCK;
    public static Item FLAGPOLE_ITEM;
    public static Item INDOOR_STAND_ITEM;
    public static Item WALL_FLAG_ITEM;
    public static Item DESK_FLAG_ITEM;
    public static Item DOUBLE_DESK_FLAG_ITEM;
    public static Item CUSTOM_FLAG_ITEM;
    public static BlockEntityType<FlagBlockEntity> FLAG_BLOCK_ENTITY;
    public static BlockEntityType<DeskFlagBlockEntity> DESK_FLAG_BLOCK_ENTITY;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ResourceKey<Block> flagpoleBlockKey = ResourceKey.create(Registries.BLOCK, id("flagpole"));
        FLAGPOLE_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                flagpoleBlockKey,
                new FlagpoleBlock(BlockBehaviour.Properties.of()
                        .setId(flagpoleBlockKey)
                        .strength(1.5f, 3.0f)
                        .lightLevel(state -> (state.getValue(FlagpoleBlock.AXIS) == Direction.Axis.Y
                                && state.getValue(FlagpoleBlock.LIT)
                                && (state.getValue(FlagpoleBlock.PART) == FlagpoleBlock.PolePart.TOP
                                || state.getValue(FlagpoleBlock.PART) == FlagpoleBlock.PolePart.SINGLE)) ? 15 : 0)
                        .noOcclusion())
        );

        ResourceKey<Block> indoorStandBlockKey = ResourceKey.create(Registries.BLOCK, id("indoor_stand"));
        INDOOR_STAND_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                indoorStandBlockKey,
                new IndoorStandBlock(BlockBehaviour.Properties.of()
                        .setId(indoorStandBlockKey)
                        .strength(1.2f, 2.5f)
                        .noOcclusion())
        );

        ResourceKey<Block> wallFlagBlockKey = ResourceKey.create(Registries.BLOCK, id("wall_flag"));
        WALL_FLAG_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                wallFlagBlockKey,
                new WallFlagBlock(BlockBehaviour.Properties.of()
                        .setId(wallFlagBlockKey)
                        .strength(1.0f, 2.0f)
                        .noOcclusion())
        );

        ResourceKey<Block> deskFlagBlockKey = ResourceKey.create(Registries.BLOCK, id("desk_flag"));
        DESK_FLAG_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                deskFlagBlockKey,
                new DeskFlagBlock(BlockBehaviour.Properties.of()
                        .setId(deskFlagBlockKey)
                        .strength(0.8f, 1.5f)
                        .noOcclusion(), false)
        );

        ResourceKey<Block> doubleDeskFlagBlockKey = ResourceKey.create(Registries.BLOCK, id("double_desk_flag"));
        DOUBLE_DESK_FLAG_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                doubleDeskFlagBlockKey,
                new DeskFlagBlock(BlockBehaviour.Properties.of()
                        .setId(doubleDeskFlagBlockKey)
                        .strength(0.8f, 1.5f)
                        .noOcclusion(), true)
        );

        ResourceKey<Block> flagBlockKey = ResourceKey.create(Registries.BLOCK, id("flag"));
        FLAG_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                flagBlockKey,
                new FlagBlock(BlockBehaviour.Properties.of()
                        .setId(flagBlockKey)
                        .strength(0.8f, 1.5f)
                        .lightLevel(state -> (state.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.POLE
                                && state.getValue(FlagBlock.LIT)
                                && state.getValue(FlagBlock.TOP)) ? 15 : 0)
                        .noOcclusion())
        );

        ResourceKey<Item> flagpoleItemKey = ResourceKey.create(Registries.ITEM, id("flagpole"));
        FLAGPOLE_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                flagpoleItemKey,
                new BlockItem(FLAGPOLE_BLOCK, new Item.Properties().setId(flagpoleItemKey).useBlockDescriptionPrefix())
        );

        ResourceKey<Item> indoorStandItemKey = ResourceKey.create(Registries.ITEM, id("indoor_stand"));
        INDOOR_STAND_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                indoorStandItemKey,
                new BlockItem(INDOOR_STAND_BLOCK, new Item.Properties().setId(indoorStandItemKey).useBlockDescriptionPrefix())
        );

        ResourceKey<Item> wallFlagItemKey = ResourceKey.create(Registries.ITEM, id("wall_flag"));
        WALL_FLAG_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                wallFlagItemKey,
                new BlockItem(WALL_FLAG_BLOCK, new Item.Properties().setId(wallFlagItemKey).useBlockDescriptionPrefix())
        );

        ResourceKey<Item> deskFlagItemKey = ResourceKey.create(Registries.ITEM, id("desk_flag"));
        DESK_FLAG_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                deskFlagItemKey,
                new BlockItem(DESK_FLAG_BLOCK, new Item.Properties().setId(deskFlagItemKey).useBlockDescriptionPrefix())
        );

        ResourceKey<Item> doubleDeskFlagItemKey = ResourceKey.create(Registries.ITEM, id("double_desk_flag"));
        DOUBLE_DESK_FLAG_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                doubleDeskFlagItemKey,
                new BlockItem(DOUBLE_DESK_FLAG_BLOCK, new Item.Properties().setId(doubleDeskFlagItemKey).useBlockDescriptionPrefix())
        );

        ResourceKey<Item> customItemKey = ResourceKey.create(Registries.ITEM, id("custom_flag"));
        CUSTOM_FLAG_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                customItemKey,
                new FlagItem(FLAG_BLOCK, new Item.Properties().setId(customItemKey), FlagBlockEntity.DEFAULT_FLAG_ID)
        );

        FLAG_BLOCK_ENTITY = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                id("flag"),
                FabricBlockEntityTypeBuilder.create(FlagBlockEntity::new, FLAG_BLOCK, WALL_FLAG_BLOCK).build()
        );

        DESK_FLAG_BLOCK_ENTITY = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                id("desk_flag"),
                FabricBlockEntityTypeBuilder.create(DeskFlagBlockEntity::new, DESK_FLAG_BLOCK, DOUBLE_DESK_FLAG_BLOCK).build()
        );

        // Register networking payloads
        PayloadTypeRegistry.clientboundPlay().registerLarge(
                FlagSyncPayload.TYPE,
                FlagSyncPayload.STREAM_CODEC,
                4 * 1024 * 1024
        );
        PayloadTypeRegistry.clientboundPlay().register(
                WindSyncPayload.TYPE,
                WindSyncPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                OpenDesignerPayload.TYPE,
                OpenDesignerPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.serverboundPlay().registerLarge(
                FlagUploadPayload.TYPE,
                FlagUploadPayload.STREAM_CODEC,
                512 * 1024
        );
        PayloadTypeRegistry.serverboundPlay().register(
                DeskFlagUpdatePayload.TYPE,
                DeskFlagUpdatePayload.STREAM_CODEC
        );

        ServerPlayNetworking.registerGlobalReceiver(DeskFlagUpdatePayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (player.blockPosition().distSqr(payload.pos()) <= 64.0 * 64.0
                    && player.level().getBlockEntity(payload.pos()) instanceof DeskFlagBlockEntity be) {
                be.setFlags(payload.leftFlagId(), payload.rightFlagId());
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(FlagUploadPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            String cleanId = FlagImageManager.sanitizeId(payload.flagId());
            if (FlagImageManager.saveUploadedFlag(cleanId, payload.pngBytes())) {
                FlagImageManager.syncToAll(context.server());
                ItemStack stack = FlagItem.createForFlag(cleanId, FlagSize.SMALL);
                if (!player.getInventory().add(stack)) {
                    player.spawnAtLocation(player.level(), stack);
                }
                player.sendOverlayMessage(Component.literal("Saved & synced flag: " + cleanId));
            } else {
                player.sendOverlayMessage(Component.literal("Failed to save flag '" + payload.flagId() + "'"));
            }
        });

        // Creative tab entries
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            entries.accept(FLAGPOLE_ITEM);
            entries.accept(INDOOR_STAND_ITEM);
            entries.accept(WALL_FLAG_ITEM);
            entries.accept(DESK_FLAG_ITEM);
            entries.accept(DOUBLE_DESK_FLAG_ITEM);
            entries.accept(CUSTOM_FLAG_ITEM);
        });

        // Load custom PNG/JPG flags on startup and sync flags + wind to players on join
        FlagImageManager.reloadFromDisk();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> FlagImageManager.reloadFromDisk());
        ServerTickEvents.END_SERVER_TICK.register(WindManager::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            FlagImageManager.syncToPlayer(handler.getPlayer());
            WindManager.syncToPlayer(handler.getPlayer());
        });

        // Commands: /kmbflags list | reload | give <flag> | set <flag>
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("kmbflags")
                    .then(Commands.literal("list").executes(ctx -> {
                        List<String> all = FlagImageManager.getAllFlagIds();
                        ctx.getSource().sendSuccess(() -> Component.literal(
                                "Available flags (" + all.size() + "): " + String.join(", ", all)
                                        + "\nDrop .png/.jpg/.jpeg files into: config/kmb_flags/flags/"
                        ), false);
                        return all.size();
                    }))
                    .then(Commands.literal("reload").executes(ctx -> {
                        int count = FlagImageManager.reloadFromDisk();
                        FlagImageManager.syncToAll(ctx.getSource().getServer());
                        ctx.getSource().sendSuccess(() -> Component.literal(
                                "Reloaded " + count + " custom flag(s) and synced to all players."
                        ), true);
                        return count;
                    }))
                    .then(Commands.literal("give")
                            .then(Commands.argument("flag", StringArgument.word())
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        String flag = FlagImageManager.sanitizeId(StringArgument.getString(ctx, "flag"));
                                        ItemStack stack = FlagItem.createForFlag(flag, FlagSize.SMALL);
                                        if (!player.getInventory().add(stack)) {
                                            player.spawnAtLocation(player.level(), stack);
                                        }
                                        ctx.getSource().sendSuccess(() -> Component.literal("Gave flag: " + flag), false);
                                        return 1;
                                    })
                                    .then(Commands.argument("size", StringArgument.word())
                                            .executes(ctx -> {
                                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                String flag = FlagImageManager.sanitizeId(StringArgument.getString(ctx, "flag"));
                                                FlagSize size = FlagSize.byId(StringArgument.getString(ctx, "size"));
                                                ItemStack stack = FlagItem.createForFlag(flag, size);
                                                if (!player.getInventory().add(stack)) {
                                                    player.spawnAtLocation(player.level(), stack);
                                                }
                                                ctx.getSource().sendSuccess(() -> Component.literal("Gave flag: " + flag + " (" + size.displayName + ")"), false);
                                                return 1;
                                            }))))
                    .then(Commands.literal("size")
                            .then(Commands.argument("size", StringArgument.word())
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        FlagSize size = FlagSize.byId(StringArgument.getString(ctx, "size"));
                                        HitResult hit = player.pick(12.0, 0.0f, false);
                                        if (hit instanceof BlockHitResult bhr &&
                                                player.level().getBlockEntity(bhr.getBlockPos()) instanceof FlagBlockEntity be) {
                                            be.setFlagSize(size);
                                            ctx.getSource().sendSuccess(() -> Component.literal("Set flag size to: " + size.displayName), false);
                                            return 1;
                                        }
                                        ctx.getSource().sendFailure(Component.literal("Look directly at a placed Flag block. Sizes: " + FlagSize.allIdsSummary()));
                                        return 0;
                                    })))
                    .then(Commands.literal("draw")
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                ServerPlayNetworking.send(player, new OpenDesignerPayload("my_flag"));
                                return 1;
                            })
                            .then(Commands.argument("name", StringArgument.word())
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        String name = FlagImageManager.sanitizeId(StringArgument.getString(ctx, "name"));
                                        ServerPlayNetworking.send(player, new OpenDesignerPayload(name.isEmpty() ? "my_flag" : name));
                                        return 1;
                                    })))
                    .then(Commands.literal("wind")
                            .executes(ctx -> {
                                WindDirection dir = WindManager.getCurrentDirection();
                                int pct = Math.round(WindManager.getEffectiveWindSpeed() * 100);
                                int secs = Math.max(0, WindManager.getTicksUntilChange() / 20);
                                String mode = WindManager.isManualSpeedOverride() ? "manual" : "auto/weather";
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "Wind: " + dir.displayName + " (" + dir.shortName.toUpperCase()
                                                + ") at " + pct + "% [" + mode + "] — next shift in "
                                                + (secs / 60) + "m " + (secs % 60) + "s"
                                ), false);
                                return 1;
                            })
                            .then(Commands.literal("speed")
                                    .then(Commands.argument("value", StringArgument.word())
                                            .executes(ctx -> {
                                                String raw = StringArgument.getString(ctx, "value");
                                                if ("auto".equalsIgnoreCase(raw)) {
                                                    WindManager.clearManualSpeed(ctx.getSource().getServer());
                                                    int pct = Math.round(WindManager.getEffectiveWindSpeed() * 100);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "Wind speed returned to auto/weather (" + pct + "%)"
                                                    ), true);
                                                    return 1;
                                                }
                                                try {
                                                    int pct = Integer.parseInt(raw.replace("%", ""));
                                                    if (pct < 0 || pct > 100) {
                                                        throw new NumberFormatException();
                                                    }
                                                    WindManager.setManualSpeed(ctx.getSource().getServer(), pct / 100.0f);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "Wind speed set to " + pct + "%"
                                                    ), true);
                                                    return 1;
                                                } catch (NumberFormatException e) {
                                                    ctx.getSource().sendFailure(Component.literal(
                                                            "Use a number 0-100 or 'auto' (e.g. /kmbflags wind speed 85)"
                                                    ));
                                                    return 0;
                                                }
                                            })))
                            .then(Commands.argument("direction", StringArgument.word())
                                    .executes(ctx -> {
                                        String arg = StringArgument.getString(ctx, "direction");
                                        if ("random".equalsIgnoreCase(arg)) {
                                            WindManager.pickNewRandomWind(ctx.getSource().getServer());
                                            WindDirection dir = WindManager.getCurrentDirection();
                                            int pct = Math.round(WindManager.getEffectiveWindSpeed() * 100);
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "Wind shifted to: " + dir.displayName + " (" + dir.shortName.toUpperCase() + ") at " + pct + "%"
                                            ), true);
                                            return 1;
                                        }
                                        WindDirection dir = WindDirection.parse(arg);
                                        if (dir == null) {
                                            ctx.getSource().sendFailure(Component.literal(
                                                    "Invalid direction. Use: n, ne, e, se, s, sw, w, nw, random, or 'speed <0-100|auto>'"
                                            ));
                                            return 0;
                                        }
                                        WindManager.setDirection(ctx.getSource().getServer(), dir);
                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                "Wind set to: " + dir.displayName + " (" + dir.shortName.toUpperCase() + ")"
                                        ), true);
                                        return 1;
                                    })))
                    .then(Commands.literal("set")
                            .then(Commands.argument("flag", StringArgument.word())
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        String flag = FlagImageManager.sanitizeId(StringArgument.getString(ctx, "flag"));
                                        HitResult hit = player.pick(6.0, 0.0f, false);
                                        if (hit instanceof BlockHitResult bhr &&
                                                player.level().getBlockEntity(bhr.getBlockPos()) instanceof FlagBlockEntity be) {
                                            be.setFlagId(flag);
                                            ctx.getSource().sendSuccess(() -> Component.literal("Set flag at " + bhr.getBlockPos().toShortString() + " to: " + flag), false);
                                            return 1;
                                        }
                                        ctx.getSource().sendFailure(Component.literal("Look directly at a placed Flag block within 6 blocks."));
                                        return 0;
                                    }))));
        });

        LOGGER.info("KMB Flags initialized! Loaded flags: {}", FlagImageManager.getAllFlagIds());
    }
}
