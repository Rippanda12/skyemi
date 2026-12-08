package dev.rippanda12.skyemi.data;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** One item file from the NEU repo ({@code items/<ID>.json}). Plain data; safe to build off-thread. */
public record SkyItem(
        String id,
        String minecraftId,
        int damage,
        String displayName,
        List<String> lore,
        String nbt,
        String craftText,
        String infoType,
        List<String> info,
        List<JsonObject> recipes,
        @Nullable String slayerReq,
        boolean vanilla,
        @Nullable String island,
        int x, int y, int z
) {
    /** Display name without § codes. */
    public String plainName() {
        return SkyText.strip(displayName);
    }

    /**
     * Item type from the rarity line at the end of the lore ("§6§lLEGENDARY DUNGEON SWORD" → "SWORD"),
     * or null when the last line isn't a rarity line.
     */
    public @Nullable String typeFromLore() {
        if (lore.isEmpty()) return null;
        String line = SkyText.strip(lore.getLast()).toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z ]", " ").trim();
        java.util.regex.Matcher m = RARITY_LINE.matcher(line);
        return m.matches() ? m.group(1).trim().replaceAll("\\s+", " ") : null;
    }

    private static final java.util.regex.Pattern RARITY_LINE = java.util.regex.Pattern.compile(
            "^(?:(?:VERY SPECIAL|COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL|ULTIMATE|ADMIN|SUPREME)\\s+)+(?:DUNGEON\\s+)?(\\S.*)$");

    public boolean hasRecipes() {
        return !recipes.isEmpty();
    }
}
