package com.kingmidnightbreeze.flags;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Random;

public final class WindManager {
    private static final int MIN_DURATION_TICKS = 5 * 60 * 20;   // 5 minutes
    private static final int MAX_DURATION_TICKS = 30 * 60 * 20;  // 30 minutes
    private static final Random RANDOM = new Random();

    private static WindDirection currentDirection = WindDirection.byOrdinal(RANDOM.nextInt(WindDirection.values().length));
    private static float baseWindSpeed = nextRandomClearSpeed(); // 0.15 .. 0.70 on clear days
    private static float effectiveWindSpeed = baseWindSpeed;
    private static Float manualSpeedOverride = null; // null = automatic + weather-driven
    private static int ticksUntilChange = nextRandomDuration();
    private static int weatherCheckCooldown = 0;

    private WindManager() {}

    public static WindDirection getCurrentDirection() {
        return currentDirection;
    }

    public static float getEffectiveWindSpeed() {
        return effectiveWindSpeed;
    }

    public static boolean isManualSpeedOverride() {
        return manualSpeedOverride != null;
    }

    public static int getTicksUntilChange() {
        return ticksUntilChange;
    }

    public static void tick(MinecraftServer server) {
        boolean changed = false;

        if (--ticksUntilChange <= 0) {
            pickNewRandomWind(server);
            return;
        }

        // Check overworld weather every second (20 ticks)
        if (--weatherCheckCooldown <= 0) {
            weatherCheckCooldown = 20;
            float computed = computeEffectiveSpeed(server);
            if (Math.abs(computed - effectiveWindSpeed) > 0.02f) {
                effectiveWindSpeed = computed;
                changed = true;
            }
        }

        if (changed) {
            syncToAll(server);
        }
    }

    private static float computeEffectiveSpeed(MinecraftServer server) {
        if (manualSpeedOverride != null) {
            return manualSpeedOverride;
        }
        if (server != null) {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
                if (overworld.isThundering()) {
                    // Thunderstorm: 88% - 95% speed
                    return Math.max(baseWindSpeed, 0.90f);
                }
                if (overworld.isRaining()) {
                    // Rain: 80% - 88% speed
                    return Math.max(baseWindSpeed, 0.82f);
                }
            }
        }
        return baseWindSpeed;
    }

    public static void pickNewRandomWind(MinecraftServer server) {
        WindDirection[] all = WindDirection.values();
        WindDirection next = currentDirection;
        while (next == currentDirection) {
            next = all[RANDOM.nextInt(all.length)];
        }
        currentDirection = next;
        baseWindSpeed = nextRandomClearSpeed();
        ticksUntilChange = nextRandomDuration();
        effectiveWindSpeed = computeEffectiveSpeed(server);

        KmbFlagsMod.LOGGER.info("Wind shifted to {} at {}% speed (next shift in {}m {}s)",
                currentDirection.displayName,
                Math.round(effectiveWindSpeed * 100),
                (ticksUntilChange / 20) / 60,
                (ticksUntilChange / 20) % 60);
        if (server != null) {
            syncToAll(server);
        }
    }

    public static void setDirection(MinecraftServer server, WindDirection direction) {
        currentDirection = direction;
        ticksUntilChange = nextRandomDuration();
        effectiveWindSpeed = computeEffectiveSpeed(server);
        if (server != null) {
            syncToAll(server);
        }
    }

    public static void setManualSpeed(MinecraftServer server, float speed01) {
        manualSpeedOverride = Math.max(0.0f, Math.min(1.0f, speed01));
        effectiveWindSpeed = manualSpeedOverride;
        if (server != null) {
            syncToAll(server);
        }
    }

    public static void clearManualSpeed(MinecraftServer server) {
        manualSpeedOverride = null;
        effectiveWindSpeed = computeEffectiveSpeed(server);
        if (server != null) {
            syncToAll(server);
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        ServerPlayNetworking.send(player, new WindSyncPayload(currentDirection.ordinal(), effectiveWindSpeed));
    }

    public static void syncToAll(MinecraftServer server) {
        WindSyncPayload payload = new WindSyncPayload(currentDirection.ordinal(), effectiveWindSpeed);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static float nextRandomClearSpeed() {
        // 0.15 (calm light breeze) .. 0.70 (brisk clear-day wind)
        return 0.15f + RANDOM.nextFloat() * 0.55f;
    }

    private static int nextRandomDuration() {
        return MIN_DURATION_TICKS + RANDOM.nextInt(MAX_DURATION_TICKS - MIN_DURATION_TICKS + 1);
    }
}
