package dev.rippanda12.skyemi.emi.group;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.rippanda12.skyemi.data.SkyFamilies;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.rippanda12.skyemi.emi.SkyEmiPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Collapsible item-list groups (minion tiers, pet rarities, accessory chains, ...).
 * Families come from the upstream {@link FamilyResolver}; EMI has no group concept, so
 * {@link #collapse} rewrites the index list after every search, replacing a family's
 * members with one {@link SkyGroupIngredient} unless the group is expanded.
 */
public final class SkyGroups {

    private static final Pattern TRAILING_TIER = Pattern.compile("\\s+(?:[IVXL]+|\\d+)$");
    private static final Pattern PET_LEVEL = Pattern.compile("^\\[Lvl \\{LVL}]\\s*");

    private static volatile Map<String, SkyGroupIngredient> byMember = Map.of();
    private static final Set<String> expanded = ConcurrentHashMap.newKeySet();

    private SkyGroups() {
    }

    /** Rebuild groups from the stacks just registered with EMI (keyed by SkyBlock id). */
    public static void rebuild(SkyItemIndex items, Map<String, EmiStack> stacks) {
        Map<String, SkyGroupIngredient> map = new HashMap<>();
        for (SkyFamilies.Family family : SkyFamilies.build(items)) {
            List<EmiStack> members = new ArrayList<>();
            for (String id : family.members()) {
                EmiStack s = stacks.get(id);
                if (s != null && !map.containsKey(id)) members.add(s);
            }
            if (members.size() < 2) continue;
            SkyGroupIngredient group = new SkyGroupIngredient(family.id(), nameFor(family, items), members);
            for (EmiStack s : members) {
                map.put(SkyEmiPlugin.skyblockId(s), group);
            }
        }
        byMember = Map.copyOf(map);
        org.slf4j.LoggerFactory.getLogger("skyemi").info("Built {} item groups covering {} items",
                map.values().stream().distinct().count(), map.size());
    }

    public static boolean isExpanded(SkyGroupIngredient group) {
        return expanded.contains(group.id());
    }

    public static void toggle(SkyGroupIngredient group) {
        if (!expanded.remove(group.id())) expanded.add(group.id());
    }

    /**
     * Rewrite an index/search result list so collapsed groups occupy one slot. An expanded
     * group lists its members right after the group slot, in family (tier) order, so
     * unrelated items sorted between members never end up inside the group.
     */
    public static List<? extends EmiIngredient> collapse(List<? extends EmiIngredient> in) {
        Map<String, SkyGroupIngredient> groups = byMember;
        if (groups.isEmpty() || in == null) return in;

        // Which members of each group survived the current search.
        Map<SkyGroupIngredient, Set<EmiStack>> present = new HashMap<>();
        for (EmiIngredient ing : in) {
            if (ing instanceof EmiStack stack) {
                String id = SkyEmiPlugin.skyblockId(stack);
                SkyGroupIngredient group = id != null ? groups.get(id) : null;
                if (group != null) present.computeIfAbsent(group, g -> new HashSet<>()).add(stack);
            }
        }

        List<EmiIngredient> out = new ArrayList<>(in.size());
        Set<SkyGroupIngredient> emitted = new HashSet<>();
        for (EmiIngredient ing : in) {
            if (ing instanceof EmiStack stack) {
                String id = SkyEmiPlugin.skyblockId(stack);
                SkyGroupIngredient group = id != null ? groups.get(id) : null;
                if (group != null) {
                    if (emitted.add(group)) {
                        out.add(group);
                        if (isExpanded(group)) {
                            Set<EmiStack> matched = present.get(group);
                            for (EmiStack member : group.getEmiStacks()) {
                                if (matched.contains(member)) out.add(member);
                            }
                        }
                    }
                    continue;
                }
            }
            out.add(ing);
        }
        return out;
    }

    private static String nameFor(SkyFamilies.Family family, SkyItemIndex items) {
        SkyItem first = items.get(family.members().getFirst());
        String display = first != null ? SkyText.strip(first.displayName()).trim() : "";
        if (display.isEmpty()) return family.id();
        String noPet = PET_LEVEL.matcher(display).replaceFirst("");
        if (!noPet.equals(display)) return noPet.trim() + " Pet";
        return TRAILING_TIER.matcher(display).replaceFirst("");
    }
}
