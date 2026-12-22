package com.kingmidnightbreeze.flags.client;

import com.kingmidnightbreeze.flags.WindDirection;

public final class ClientWindState {
    private static volatile WindDirection targetDirection = WindDirection.E;
    private static volatile float targetSpeed = 0.45f;

    private static float currentYaw = WindDirection.E.yawDegrees;
    private static float currentSpeed = 0.45f;
    private static double windTime = 0.0; // smoothly integrated phase time so speed changes never stutter!
    private static long lastUpdateNanos = System.nanoTime();
    private static boolean initialized = false;

    private ClientWindState() {}

    public static void setTarget(WindDirection direction, float speed) {
        targetDirection = direction;
        targetSpeed = Math.max(0.0f, Math.min(1.0f, speed));
        if (!initialized) {
            currentYaw = direction.yawDegrees;
            currentSpeed = targetSpeed;
            initialized = true;
        }
    }

    private static void step() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, Math.max(0.0f, (now - lastUpdateNanos) / 1_000_000_000.0f));
        lastUpdateNanos = now;
        if (dt <= 0.0f) {
            return;
        }

        // Smoothly swing yaw toward target wind direction
        float target = targetDirection.yawDegrees;
        float diff = wrapDegrees(target - currentYaw);
        if (Math.abs(diff) < 0.05f) {
            currentYaw = target;
        } else {
            currentYaw = wrapDegrees(currentYaw + diff * Math.min(1.0f, dt * 1.8f));
        }

        // Smoothly ramp wind speed (~3 seconds transition when rain/thunder starts or stops)
        float sDiff = targetSpeed - currentSpeed;
        if (Math.abs(sDiff) < 0.002f) {
            currentSpeed = targetSpeed;
        } else {
            currentSpeed += sDiff * Math.min(1.0f, dt * 0.9f);
        }

        // Integrate wind-scaled tick time (20 ticks/sec * speed multiplier)
        float speedMult = 0.35f + 1.90f * currentSpeed;
        windTime += dt * 20.0 * speedMult;
        if (windTime > 1_000_000.0) {
            windTime -= 1_000_000.0;
        }
    }

    public static float getSmoothedYaw() {
        step();
        return currentYaw;
    }

    public static float getSmoothedSpeed() {
        step();
        return currentSpeed;
    }

    public static float getWindTime() {
        step();
        return (float) windTime;
    }

    private static float wrapDegrees(float deg) {
        float d = deg % 360.0f;
        if (d >= 180.0f) d -= 360.0f;
        if (d < -180.0f) d += 360.0f;
        return d;
    }
}
