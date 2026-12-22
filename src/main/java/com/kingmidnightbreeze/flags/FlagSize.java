package com.kingmidnightbreeze.flags;

import java.util.Locale;

public enum FlagSize {
    SMALL("small", "Small (1.5x1)", 1.5f, 1.0f, 5, 0.0625f, 0.12f, 0.14f, 0.65f, 0.11f),
    MEDIUM_3X5("3x5", "3x5", 5.0f, 3.0f, 10, 0.11f, 1.10f, 0.36f, 0.45f, 0.058f),
    LARGE_6X10("6x10", "6x10", 10.0f, 6.0f, 15, 0.16f, 2.40f, 0.65f, 0.35f, 0.035f),
    HUGE_9X15("9x15", "9x15", 15.0f, 9.0f, 20, 0.21f, 3.80f, 0.95f, 0.28f, 0.025f),
    COLOSSAL_12X20("12x20", "12x20", 20.0f, 12.0f, 25, 0.26f, 5.20f, 1.25f, 0.24f, 0.019f);

    public final String id;
    public final String displayName;
    public final float length;
    public final float height;
    public final int strips;
    public final float halfThickness;
    public final float droop;
    public final float waveAmplitude;
    public final float phaseStep;
    public final float waveSpeed;

    FlagSize(
            String id,
            String displayName,
            float length,
            float height,
            int strips,
            float halfThickness,
            float droop,
            float waveAmplitude,
            float phaseStep,
            float waveSpeed
    ) {
        this.id = id;
        this.displayName = displayName;
        this.length = length;
        this.height = height;
        this.strips = strips;
        this.halfThickness = halfThickness;
        this.droop = droop;
        this.waveAmplitude = waveAmplitude;
        this.phaseStep = phaseStep;
        this.waveSpeed = waveSpeed;
    }

    public FlagSize next() {
        FlagSize[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static FlagSize byId(String raw) {
        if (raw == null || raw.isEmpty()) {
            return SMALL;
        }
        String lower = raw.toLowerCase(Locale.ROOT).trim();
        for (FlagSize s : values()) {
            if (s.id.equals(lower)) {
                return s;
            }
        }
        return switch (lower) {
            case "medium", "5x3" -> MEDIUM_3X5;
            case "large", "10x6" -> LARGE_6X10;
            case "huge", "15x9" -> HUGE_9X15;
            case "colossal", "giant", "20x12" -> COLOSSAL_12X20;
            default -> SMALL;
        };
    }

    public static String allIdsSummary() {
        StringBuilder sb = new StringBuilder();
        for (FlagSize s : values()) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(s.id);
        }
        return sb.toString();
    }
}
