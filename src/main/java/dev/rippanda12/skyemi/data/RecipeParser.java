package dev.rippanda12.skyemi.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns the raw recipe objects kept on {@link SkyItem} into {@link SkyRecipeDef}s. Unknown types are skipped. */
public final class RecipeParser {
    private static final String[] SLOTS = {"A1", "A2", "A3", "B1", "B2", "B3", "C1", "C2", "C3"};

    private RecipeParser() {}

    public static List<SkyRecipeDef> parse(SkyItem item) {
        List<SkyRecipeDef> out = new ArrayList<>(item.recipes().size());
        for (JsonObject o : item.recipes()) {
            try {
                SkyRecipeDef r = one(o);
                if (r != null) out.add(r);
            } catch (RuntimeException ignored) {
                // One malformed recipe shouldn't hide the item's others.
            }
        }
        return out;
    }

    private static @Nullable SkyRecipeDef one(JsonObject o) {
        return switch (str(o, "type", "crafting")) {
            case "crafting" -> {
                Map<String, String> grid = new LinkedHashMap<>();
                for (String slot : SLOTS) {
                    String v = str(o, slot, "");
                    if (!v.isEmpty()) grid.put(slot, v);
                }
                yield grid.isEmpty() ? null : new SkyRecipeDef.Crafting(grid, num(o, "count", 1), str(o, "overrideOutputId", null));
            }
            case "forge" -> new SkyRecipeDef.Forge(strings(o, "inputs"), num(o, "count", 1),
                    str(o, "overrideOutputId", null), num(o, "duration", 0));
            case "npc_shop" -> new SkyRecipeDef.NpcShop(strings(o, "cost"), str(o, "result", null));
            case "trade" -> new SkyRecipeDef.Trade(str(o, "cost", null), str(o, "result", null), num(o, "min", 0), num(o, "max", 0));
            case "katgrade" -> new SkyRecipeDef.KatGrade(str(o, "input", null), str(o, "output", null), strings(o, "items"),
                    (long) dbl(o, "coins"), num(o, "time", 0));
            case "drops" -> {
                List<SkyRecipeDef.Drops.Drop> drops = new ArrayList<>();
                if (o.get("drops") instanceof JsonArray arr) {
                    for (JsonElement e : arr) {
                        if (e instanceof JsonObject d && d.has("id")) drops.add(new SkyRecipeDef.Drops.Drop(str(d, "id", ""), str(d, "chance", null)));
                        else if (e.isJsonPrimitive()) drops.add(new SkyRecipeDef.Drops.Drop(e.getAsString(), null));
                    }
                }
                yield new SkyRecipeDef.Drops(str(o, "name", ""), num(o, "level", 0), (long) dbl(o, "coins"), num(o, "combat_xp", 0), drops);
            }
            default -> null;
        };
    }

    private static String str(JsonObject o, String k, String d) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : d;
    }

    private static int num(JsonObject o, String k, int d) {
        JsonElement e = o.get(k);
        if (e == null || !e.isJsonPrimitive()) return d;
        try { return (int) Math.round(e.getAsDouble()); } catch (NumberFormatException ex) { return d; }
    }

    private static double dbl(JsonObject o, String k) {
        JsonElement e = o.get(k);
        try { return e != null && e.isJsonPrimitive() ? e.getAsDouble() : 0; } catch (NumberFormatException ex) { return 0; }
    }

    private static List<String> strings(JsonObject o, String k) {
        JsonElement e = o.get(k);
        List<String> out = new ArrayList<>();
        if (e instanceof JsonArray arr) { for (JsonElement x : arr) if (x.isJsonPrimitive()) out.add(x.getAsString()); }
        else if (e != null && e.isJsonPrimitive()) out.add(e.getAsString());
        return out;
    }
}
