package dev.rippanda12.skyemi.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Groups related repo items so the sidebar can collapse them into one slot. Rules, first match wins:
 * <ol>
 *   <li>levels: {@code X;1}, {@code X;2} … (pets, enchanted books, runes, shards);</li>
 *   <li>tiers: {@code X_1}, {@code X_2} … (minions, upgradeable accessories);</li>
 *   <li>accessory upgrades: {@code X_TALISMAN} → {@code X_RING} → {@code X_ARTIFACT} → {@code X_RELIC};</li>
 *   <li>armor and equipment sets sharing a prefix, Crimson-style tier prefixes folded together;</li>
 *   <li>starred dungeon items with their base ({@code STARRED_X} + {@code X});</li>
 *   <li>materials: {@code X}, {@code ENCHANTED_X}, {@code ENCHANTED_X_BLOCK}.</li>
 * </ol>
 * Only groups with at least two members are kept.
 */
public final class SkyFamilies {

    /** {@code members} are repo ids in display order. */
    public record Family(String id, List<String> members) {}

    private static final Pattern LEVEL = Pattern.compile("^(.+);(\\d+)$");
    private static final Pattern TIER = Pattern.compile("^(.+?)_(\\d+)$");
    private static final List<String> ACCESSORY = List.of("TALISMAN", "RING", "ARTIFACT", "RELIC");
    private static final List<String> PIECES = List.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS",
            "NECKLACE", "CLOAK", "BELT", "GLOVES", "BRACELET", "GAUNTLET");
    private static final List<String> ARMOR_TIERS = List.of("HOT", "BURNING", "FIERY", "INFERNAL");

    private SkyFamilies() {}

    public static List<Family> build(SkyItemIndex index) {
        List<String> ids = new ArrayList<>();
        for (SkyItem item : index.listed()) ids.add(item.id());
        ids.sort(Comparator.naturalOrder());
        Set<String> taken = new HashSet<>();
        List<Family> out = new ArrayList<>();

        group(out, taken, ids, "level", id -> match(LEVEL, id), id -> number(LEVEL, id));
        group(out, taken, ids, "tier", id -> match(TIER, id), id -> number(TIER, id));
        group(out, taken, ids, "accessory", SkyFamilies::accessoryBase, id -> ACCESSORY.indexOf(id.substring(id.lastIndexOf('_') + 1)));
        group(out, taken, ids, "armor", SkyFamilies::armorBase, SkyFamilies::armorOrder);
        group(out, taken, ids, "starred", id -> id.startsWith("STARRED_") ? id.substring(8) : index.get("STARRED_" + id) != null ? id : null,
                id -> id.startsWith("STARRED_") ? 1 : 0);
        group(out, taken, ids, "material", id -> materialBase(id, index), id -> id.startsWith("ENCHANTED_") ? id.endsWith("_BLOCK") ? 2 : 1 : 0);
        return out;
    }

    private interface Key { String of(String id); }
    private interface Order { int of(String id); }

    private static void group(List<Family> out, Set<String> taken, List<String> ids, String kind, Key key, Order order) {
        Map<String, List<String>> byKey = new LinkedHashMap<>();
        for (String id : ids) {
            if (taken.contains(id)) continue;
            String k = key.of(id);
            if (k != null) byKey.computeIfAbsent(k, x -> new ArrayList<>()).add(id);
        }
        for (var e : byKey.entrySet()) {
            List<String> members = e.getValue();
            if (members.size() < 2) continue;
            members.sort(Comparator.comparingInt(order::of).thenComparing(Comparator.naturalOrder()));
            taken.addAll(members);
            out.add(new Family(kind + ":" + e.getKey(), List.copyOf(members)));
        }
    }

    private static String match(Pattern p, String id) {
        Matcher m = p.matcher(id);
        return m.matches() ? m.group(1) : null;
    }

    private static int number(Pattern p, String id) {
        Matcher m = p.matcher(id);
        return m.matches() ? Integer.parseInt(m.group(2)) : 0;
    }

    private static String accessoryBase(String id) {
        int us = id.lastIndexOf('_');
        return us > 0 && ACCESSORY.contains(id.substring(us + 1)) ? id.substring(0, us) : null;
    }

    private static String armorBase(String id) {
        int us = id.lastIndexOf('_');
        if (us <= 0 || !PIECES.contains(id.substring(us + 1))) return null;
        String set = id.substring(0, us);
        for (String t : ARMOR_TIERS) if (set.startsWith(t + "_")) return set.substring(t.length() + 1);
        return set;
    }

    /** Tier prefix first (plain, HOT … INFERNAL), then helmet → boots → equipment. */
    private static int armorOrder(String id) {
        int tier = 0;
        for (int i = 0; i < ARMOR_TIERS.size(); i++) if (id.startsWith(ARMOR_TIERS.get(i) + "_")) tier = i + 1;
        return tier * 100 + PIECES.indexOf(id.substring(id.lastIndexOf('_') + 1));
    }

    private static String materialBase(String id, SkyItemIndex index) {
        String base = id.startsWith("ENCHANTED_") ? id.substring(10) : id;
        if (id.startsWith("ENCHANTED_") && base.endsWith("_BLOCK")) {
            String stripped = base.substring(0, base.length() - 6);
            if (index.get("ENCHANTED_" + stripped) != null) base = stripped;
        }
        // Only a family when the enchanted form exists.
        return index.get("ENCHANTED_" + base) != null ? base : null;
    }
}
