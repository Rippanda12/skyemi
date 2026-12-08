package dev.rippanda12.skyemi.data;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** SkyBlock rarities, lowest first, with their § colour. */
public enum SkyRarity {
    COMMON("§f"), UNCOMMON("§a"), RARE("§9"), EPIC("§5"), LEGENDARY("§6"), MYTHIC("§d"), DIVINE("§b"),
    SPECIAL("§c"), VERY_SPECIAL("§c"), ULTIMATE("§4"), ADMIN("§4");

    private final String color;

    SkyRarity(String color) {
        this.color = color;
    }

    public String color() {
        return color;
    }

    /** "very special", "VERY_SPECIAL" and "Very Special" all work; null when unknown. */
    public static @Nullable SkyRarity parse(@Nullable String name) {
        if (name == null) return null;
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
