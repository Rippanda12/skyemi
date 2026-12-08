package dev.rippanda12.skyemi.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** The parts of the repo's constants/*.json we use, read once from {@link SkyData#constants()}. */
public final class SkyConstants {

    /** Essence star upgrades for one item: essence per star, plus extra "ID:COUNT" items per star. */
    public record Essence(String essenceType, Map<Integer, Integer> costsPerStar, Map<Integer, List<String>> extraItemsPerStar) {}

    /**
     * A reforge, from the blacksmith ({@code stoneId == null}) or a reforge stone. {@code itemTypes} is a
     * "/"- or ","-separated list of reforge types ("SWORD/ROD") or item ids. Ability is per rarity.
     */
    public record Reforge(@Nullable String stoneId, String reforgeName, String itemTypes, List<String> requiredRarities,
                          Map<String, String> reforgeAbility, Map<String, Number> reforgeCosts,
                          Map<String, Map<String, Number>> reforgeStats) {}

    /** An attribute shard. {@code shardId} is the in-game id ("C1"), {@code bazaarName} "SHARD_GROVE". */
    public record Shard(String internalName, String shardName, String abilityName, String rarity, String alignment,
                        List<String> family, String shardId, String bazaarName) {}

    private static volatile SkyConstants instance;

    private final Map<String, Essence> essence;
    private final List<Reforge> reforges;
    private final List<Reforge> reforgeStones;
    private final Map<String, Shard> shards;

    private SkyConstants(Map<String, JsonElement> c) {
        essence = Collections.unmodifiableMap(essence(c.get("essencecosts")));
        reforges = List.copyOf(reforges(c.get("reforges"), false));
        reforgeStones = List.copyOf(reforges(c.get("reforgestones"), true));
        shards = Collections.unmodifiableMap(shards(c.get("attribute_shards")));
    }

    /** Null until the repo has loaded. */
    public static @Nullable SkyConstants get() {
        SkyConstants s = instance;
        if (s == null && SkyData.ready()) {
            synchronized (SkyConstants.class) {
                if (instance == null) instance = new SkyConstants(SkyData.constants());
                s = instance;
            }
        }
        return s;
    }

    public Map<String, Essence> essence() { return essence; }
    public List<Reforge> reforges() { return reforges; }
    public List<Reforge> reforgeStones() { return reforgeStones; }
    /** By internal name ("ATTRIBUTE_SHARD_NATURE_ELEMENTAL;1"). */
    public Map<String, Shard> shards() { return shards; }

    /** Which item-lore types (from {@link SkyItem#typeFromLore()}) a reforge type covers; empty if it isn't one. */
    public static List<String> loreTypesFor(String reforgeType) {
        return switch (reforgeType) {
            case "ARMOR" -> List.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS");
            case "EQUIPMENT" -> List.of("NECKLACE", "CLOAK", "BELT", "GLOVES", "BRACELET");
            case "SWORD" -> List.of("SWORD", "LONGSWORD", "SLAYER SWORD");
            case "BOW" -> List.of("BOW", "SHORTBOW");
            case "ROD" -> List.of("FISHING ROD", "FISHING WEAPON");
            case "PICKAXE" -> List.of("PICKAXE", "DRILL", "GAUNTLET");
            case "AXE" -> List.of("AXE");
            case "FARMING_TOOL" -> List.of("FARMING TOOL");
            case "VACUUM" -> List.of("VACUUM");
            case "FISHING_NET" -> List.of("FISHING NET");
            case "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "CLOAK", "BELT", "NECKLACE", "GLOVES", "BRACELET" -> List.of(reforgeType);
            default -> List.of();
        };
    }

    private static Map<String, Essence> essence(@Nullable JsonElement root) {
        Map<String, Essence> out = new LinkedHashMap<>();
        if (!(root instanceof JsonObject o)) return out;
        for (var e : o.entrySet()) {
            if (!(e.getValue() instanceof JsonObject item)) continue;
            Map<Integer, Integer> costs = new TreeMap<>();
            Map<Integer, List<String>> extras = new TreeMap<>();
            for (var f : item.entrySet()) {
                Integer star = intOrNull(f.getKey());
                if (star != null && f.getValue().isJsonPrimitive()) costs.put(star, f.getValue().getAsInt());
            }
            if (item.get("items") instanceof JsonObject items) {
                for (var f : items.entrySet()) {
                    Integer star = intOrNull(f.getKey());
                    if (star != null) extras.put(star, strings(f.getValue()));
                }
            }
            if (!costs.isEmpty()) out.put(e.getKey(), new Essence(str(item, "type", ""), costs, extras));
        }
        return out;
    }

    private static List<Reforge> reforges(@Nullable JsonElement root, boolean stones) {
        List<Reforge> out = new ArrayList<>();
        if (!(root instanceof JsonObject o)) return out;
        for (var e : o.entrySet()) {
            if (!(e.getValue() instanceof JsonObject r)) continue;
            List<String> rarities = strings(r.get("requiredRarities"));
            out.add(new Reforge(stones ? str(r, "internalName", e.getKey()) : null, str(r, "reforgeName", e.getKey()),
                    itemTypes(r.get("itemTypes")), rarities, ability(r.get("reforgeAbility"), rarities),
                    numbers(r.get("reforgeCosts")), stats(r.get("reforgeStats"))));
        }
        return out;
    }

    private static Map<String, Shard> shards(@Nullable JsonElement root) {
        Map<String, Shard> out = new LinkedHashMap<>();
        if (!(root instanceof JsonObject o) || !(o.get("attributes") instanceof JsonArray arr)) return out;
        for (JsonElement el : arr) {
            if (!(el instanceof JsonObject s)) continue;
            String id = str(s, "internalName", "");
            if (id.isEmpty()) continue;
            out.put(id, new Shard(id, str(s, "displayName", ""), str(s, "abilityName", ""), str(s, "rarity", ""),
                    str(s, "alignment", ""), strings(s.get("family")), str(s, "shardId", ""), str(s, "bazaarName", "")));
        }
        return out;
    }

    /** "SWORD/ROD" stays as is; {"internalName": [...]} becomes "ID1,ID2". */
    private static String itemTypes(@Nullable JsonElement e) {
        if (e == null) return "";
        if (e.isJsonPrimitive()) return e.getAsString();
        if (e instanceof JsonObject o && o.has("internalName")) return String.join(",", strings(o.get("internalName")));
        return "";
    }

    /** One string applies to every rarity; a per-rarity object is kept as is. */
    private static Map<String, String> ability(@Nullable JsonElement e, List<String> rarities) {
        Map<String, String> out = new LinkedHashMap<>();
        if (e == null) return out;
        if (e.isJsonPrimitive()) {
            for (String r : rarities) out.put(r, e.getAsString());
            if (rarities.isEmpty()) out.put("COMMON", e.getAsString());
        } else if (e instanceof JsonObject o) {
            for (var f : o.entrySet()) if (f.getValue().isJsonPrimitive()) out.put(f.getKey(), f.getValue().getAsString());
        }
        return out;
    }

    private static Map<String, Number> numbers(@Nullable JsonElement e) {
        Map<String, Number> out = new LinkedHashMap<>();
        if (e instanceof JsonObject o) {
            for (var f : o.entrySet()) if (f.getValue().isJsonPrimitive()) out.put(f.getKey(), f.getValue().getAsNumber());
        }
        return out;
    }

    private static Map<String, Map<String, Number>> stats(@Nullable JsonElement e) {
        Map<String, Map<String, Number>> out = new LinkedHashMap<>();
        if (e instanceof JsonObject o) for (var f : o.entrySet()) out.put(f.getKey(), numbers(f.getValue()));
        return out;
    }

    private static List<String> strings(@Nullable JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e instanceof JsonArray a) { for (JsonElement x : a) if (x.isJsonPrimitive()) out.add(x.getAsString()); }
        else if (e != null && e.isJsonPrimitive()) out.add(e.getAsString());
        return out;
    }

    private static String str(JsonObject o, String k, String d) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : d;
    }

    private static @Nullable Integer intOrNull(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return null; }
    }
}
