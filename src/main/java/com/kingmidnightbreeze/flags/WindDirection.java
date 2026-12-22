package com.kingmidnightbreeze.flags;

import java.util.Locale;

public enum WindDirection {
    N("n", "North", 90.0f),
    NE("ne", "Northeast", 45.0f),
    E("e", "East", 0.0f),
    SE("se", "Southeast", 315.0f),
    S("s", "South", 270.0f),
    SW("sw", "Southwest", 225.0f),
    W("w", "West", 180.0f),
    NW("nw", "Northwest", 135.0f);

    public final String shortName;
    public final String displayName;
    public final float yawDegrees;

    WindDirection(String shortName, String displayName, float yawDegrees) {
        this.shortName = shortName;
        this.displayName = displayName;
        this.yawDegrees = yawDegrees;
    }

    public static WindDirection byOrdinal(int ord) {
        WindDirection[] all = values();
        return all[Math.floorMod(ord, all.length)];
    }

    public static WindDirection parse(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        String lower = raw.toLowerCase(Locale.ROOT).trim();
        for (WindDirection d : values()) {
            if (d.shortName.equals(lower) || d.displayName.toLowerCase(Locale.ROOT).equals(lower)) {
                return d;
            }
        }
        return null;
    }
}
