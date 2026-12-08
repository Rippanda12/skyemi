package dev.rippanda12.skyemi.data;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** A recipe from a repo item file, by its "type". Ingredient refs are "ID:COUNT" strings (see {@link Ref}). */
public sealed interface SkyRecipeDef {

    /** 3x3 grid, keys A1..C3 (row letter, column digit). */
    record Crafting(Map<String, String> grid, int count, @Nullable String overrideOutputId) implements SkyRecipeDef {}

    record Forge(List<String> inputs, int count, @Nullable String overrideOutputId, int duration) implements SkyRecipeDef {}

    record NpcShop(List<String> costs, String result) implements SkyRecipeDef {}

    /** {@code min}/{@code max} are 0 when absent. */
    record Trade(String cost, String result, int min, int max) implements SkyRecipeDef {}

    record KatGrade(String input, String output, List<String> items, long coins, int time) implements SkyRecipeDef {}

    record Drops(String name, int level, long coins, int combatXp, List<Drop> drops) implements SkyRecipeDef {
        public record Drop(String id, @Nullable String chance) {}
    }

    /** "ID:COUNT" or "ID"; the count may be written as a decimal ("SKYBLOCK_COIN:2000000.0"). */
    record Ref(String id, long count) {
        public static @Nullable Ref parse(@Nullable String raw) {
            if (raw == null) return null;
            String s = raw.trim();
            if (s.isEmpty()) return null;
            int colon = s.lastIndexOf(':');
            if (colon > 0) {
                try {
                    return new Ref(s.substring(0, colon), Math.max(1, Math.round(Double.parseDouble(s.substring(colon + 1)))));
                } catch (NumberFormatException ignored) {
                }
            }
            return new Ref(s, 1);
        }
    }
}
