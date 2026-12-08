package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyConstants;
import dev.rippanda12.skyemi.SkyEmi;
import dev.rippanda12.skyemi.data.SkyItem;
import net.minecraft.ChatFormatting;

import java.util.*;

/**
 * SkyBlock "tags" for EMI's {@code #} search: rarity and item type (from the lore's last line,
 * e.g. "LEGENDARY SWORD" → rarity/legendary, type/sword), enchanted items, and for shards
 * their family, category and rarity (#shard/reptile, #shard/forest, #shard/rarity/epic).
 */
public final class SkyTags {

    private static volatile Map<String, List<String>> tags = Map.of();

    private SkyTags() {
    }

    static void rebuild() {
        if (!SkyEmi.isDataReady() || !dev.rippanda12.skyemi.data.SkyData.ready()) return;
        Map<String, List<String>> out = new HashMap<>();
        for (SkyItem item : dev.rippanda12.skyemi.data.SkyData.items().listed()) {
            List<String> t = new ArrayList<>();
            List<String> lore = item.lore();
            if (lore != null && !lore.isEmpty()) {
                String last = ChatFormatting.stripFormatting(lore.getLast()).trim().toLowerCase(Locale.ROOT);
                String[] words = last.split(" ");
                int i = 0;
                if (words.length > 0 && words[0].equals("very")) i = 2; // VERY SPECIAL
                else if (words.length > 1 && words[0].equals("special")) i = 1;
                if (i > 0) t.add("rarity/" + String.join("_", Arrays.copyOfRange(words, 0, i)));
                else if (words.length > 0 && isRarity(words[0])) { t.add("rarity/" + words[0]); i = 1; }
                if (i > 0 && words.length > i) t.add("type/" + String.join("_", Arrays.copyOfRange(words, i, words.length)));
            }
            String id = item.id();
            if (id.startsWith("ENCHANTED_")) t.add("enchanted");
            if (id.startsWith("VINYL_")) t.add("vinyl");
            if (t.contains("type/pet_item")) t.add("pet_item");
            if (lore != null && !id.endsWith("_NPC")) {
                for (String l : lore) {
                    String p = ChatFormatting.stripFormatting(l);
                    if (p == null) continue;
                    if (p.contains("Harvest Feast") && !t.contains("feastcrop")) t.add("feastcrop");
                    if (p.contains("with a Sprayonator") && !t.contains("sprayonator")) t.add("sprayonator");
                }
            }
            // Plain vanilla materials (not the vanilla tools, weapons and armor).
            if (item.vanilla() && !isVanillaGear(item.minecraftId())) t.add("vanilla");
            if (id.endsWith("_FRAGMENT")) {
                t.add("fragment");
                String name = item.displayName() == null ? "" : ChatFormatting.stripFormatting(item.displayName());
                if (name.contains("Dragon Fragment")) t.add("fragment/dragon");
            }
            if (item.displayName() != null && item.displayName().contains("[Lvl")) t.add("pet");
            if (!t.isEmpty()) out.put(id, t);
        }
        var constants = SkyConstants.get();
        if (constants != null) {
            for (SkyConstants.Shard s : constants.shards().values()) {
                List<String> t = out.computeIfAbsent(s.internalName(), k -> new ArrayList<>());
                t.add("shard");
                t.add("shard/rarity/" + s.rarity().toLowerCase(Locale.ROOT));
                if (!s.alignment().isEmpty()) t.add("shard/" + s.alignment().toLowerCase(Locale.ROOT).replace(' ', '_'));
                for (String f : s.family()) t.add("shard/" + f.toLowerCase(Locale.ROOT).replace(' ', '_'));
            }
        }
        tags = out;
    }

    private static boolean isVanillaGear(String mcId) {
        if (mcId == null) return false;
        String m = mcId.toLowerCase(Locale.ROOT);
        for (String w : new String[]{"pickaxe", "_axe", "sword", "shovel", "_hoe", "helmet", "chestplate", "leggings", "boots",
                "bow", "fishing_rod", "shears", "flint_and_steel", "trident", "shield", "elytra", "mace", "_spear", "carrot_on_a_stick"}) {
            if (m.contains(w)) return true;
        }
        return false;
    }

    private static boolean isRarity(String w) {
        return switch (w) {
            case "common", "uncommon", "rare", "epic", "legendary", "mythic", "divine", "special", "supreme", "admin" -> true;
            default -> false;
        };
    }

    /** Every tag with how many items carry it, sorted by name. */
    public static Map<String, Integer> all() {
        Map<String, Integer> out = new TreeMap<>();
        for (List<String> t : tags.values()) for (String tag : t) out.merge(tag, 1, Integer::sum);
        return out;
    }

    /** Tags of a SkyBlock id, each as "skyblock:<tag>". */
    public static List<String> of(String id) {
        return id == null ? List.of() : tags.getOrDefault(id, List.of());
    }

    /** EMI tag search: every query word piece must appear in one tag ("skyblock:" prefix optional). */
    public static boolean matches(String id, String query) {
        String q = query.toLowerCase(Locale.ROOT).replaceFirst("^skyblock:", "");
        for (String t : of(id)) if (t.contains(q)) return true;
        return false;
    }
}
