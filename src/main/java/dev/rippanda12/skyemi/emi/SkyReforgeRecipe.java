package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyConstants;
import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reforge: applicable items (+ reforge stone, or at the Blacksmith) → reforged item. The
 * applicable items form one cycling slot, so "uses" (U) on any of them lists the reforge.
 */
public class SkyReforgeRecipe extends BasicEmiRecipe {


    private final String name;
    private final boolean blacksmith;
    private final EmiStack stone;
    private final EmiIngredient applicable;
    private final String types;
    private final Map<String, String> ability;
    private final Map<String, Number> costs;
    private final Map<String, Map<String, Number>> stats;
    private final List<String> rarities;
    /** Rarity picked in the recipe view; shared by all reforge recipes. */
    private static String picked = "LEGENDARY";

    private SkyReforgeRecipe(String idPath, String name, boolean blacksmith, EmiStack stone, EmiIngredient applicable,
                             String types, Map<String, String> ability, Map<String, Number> costs,
                             Map<String, Map<String, Number>> stats, List<String> requiredRarities) {
        super(blacksmith ? SkyEmiPlugin.REFORGE : SkyEmiPlugin.REFORGE_STONE,
                SkyText.recipeId("reforge/", idPath), 160, 0);
        this.name = name;
        this.blacksmith = blacksmith;
        this.stone = stone;
        this.applicable = applicable;
        this.types = types;
        this.ability = ability == null ? Map.of() : ability;
        this.costs = costs == null ? Map.of() : costs;
        this.stats = stats == null ? Map.of() : stats;
        List<String> r = new ArrayList<>();
        for (var rar : dev.rippanda12.skyemi.data.SkyRarity.values()) {
            String n = rar.name();
            if ((requiredRarities != null && requiredRarities.contains(n)) || this.stats.containsKey(n) || this.costs.containsKey(n)) r.add(n);
        }
        if (r.isEmpty()) r.add("COMMON");
        this.rarities = r;
        int maxStats = 0;
        for (var m : this.stats.values()) maxStats = Math.max(maxStats, m.size());
        int maxAbility = 0;
        for (String a : this.ability.values()) maxAbility = Math.max(maxAbility, SkyText.strip(a).length() / 30 + 1);
        this.height = 40 + 10 * (maxStats + maxAbility + 1);
        inputs.add(applicable);
        if (!stone.isEmpty()) inputs.add(stone);
    }

    static List<EmiRecipe> generateAll(SkyConstants constants, SkyItemIndex items, Map<String, EmiStack> index) {
        List<EmiRecipe> out = new ArrayList<>();
        if (constants == null) return out;
        Map<String, List<String>> byLoreType = new HashMap<>();
        Map<String, List<String>> byVanilla = new HashMap<>();
        for (SkyItem item : items.all()) {
            String lore = item.typeFromLore();
            if (lore != null) byLoreType.computeIfAbsent(lore, k -> new ArrayList<>()).add(item.id());
            if (!item.minecraftId().isEmpty()) {
                byVanilla.computeIfAbsent(item.minecraftId(), k -> new ArrayList<>()).add(item.id());
            }
        }
        for (var r : constants.reforges()) {
            EmiIngredient app = applicable(r.itemTypes(), byLoreType, byVanilla, index);
            if (app.isEmpty()) continue;
            out.add(new SkyReforgeRecipe("blacksmith/" + sanitize(r.reforgeName()), r.reforgeName(), true,
                    EmiStack.EMPTY, app,
                    r.itemTypes(), r.reforgeAbility(), r.reforgeCosts(), r.reforgeStats(), r.requiredRarities()));
        }
        for (var s : constants.reforgeStones()) {
            EmiIngredient app = applicable(s.itemTypes(), byLoreType, byVanilla, index);
            EmiStack stone = SkyStacks.byId(s.stoneId(), 1, items);
            if (app.isEmpty() || stone.isEmpty()) continue;
            out.add(new SkyReforgeRecipe("stone/" + sanitize(s.stoneId()), s.reforgeName(), false,
                    stone, app,
                    s.itemTypes(), s.reforgeAbility(), s.reforgeCosts(), s.reforgeStats(), s.requiredRarities()));
        }
        return out;
    }

    private static EmiIngredient applicable(String itemTypes, Map<String, List<String>> byLoreType,
                                            Map<String, List<String>> byVanilla, Map<String, EmiStack> index) {
        if (itemTypes == null || itemTypes.isEmpty()) return EmiStack.EMPTY;
        Set<String> ids = new LinkedHashSet<>();
        for (String token : itemTypes.split("[,/]")) {
            String t = token.trim();
            if (t.isEmpty()) continue;
            List<String> loreTypes = SkyConstants.loreTypesFor(t);
            if (!loreTypes.isEmpty()) {
                for (String lt : loreTypes) ids.addAll(byLoreType.getOrDefault(lt, List.of()));
            } else if (index.containsKey(t)) {
                ids.add(t);
            } else if (t.indexOf(':') >= 0) {
                ids.addAll(byVanilla.getOrDefault(t, List.of()));
            }
        }
        List<EmiStack> stacks = new ArrayList<>();
        for (String id : ids) {
            EmiStack s = index.get(id);
            if (s != null) stacks.add(s);
        }
        return stacks.isEmpty() ? EmiStack.EMPTY : EmiIngredient.of(stacks);
    }

    private static String sanitize(String raw) {
        return raw == null ? "unknown" : raw.replaceAll("[^a-zA-Z0-9_-]", "_").toLowerCase();
    }

    private String rarity() {
        if (rarities.contains(picked)) return picked;
        int want = dev.rippanda12.skyemi.data.SkyRarity.valueOf(picked).ordinal();
        String best = rarities.getFirst();
        for (String r : rarities) {
            if (dev.rippanda12.skyemi.data.SkyRarity.valueOf(r).ordinal() <= want) best = r;
        }
        return best;
    }

    private static String color(String rarity) {
        var r = dev.rippanda12.skyemi.data.SkyRarity.parse(rarity);
        return r == null ? "" : r.color();
    }

    private static String statName(String key) {
        StringBuilder sb = new StringBuilder();
        for (String w : key.split("_")) {
            if (w.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase());
        }
        return sb.toString();
    }

    private static String num(Number n) {
        double d = n.doubleValue();
        return d == Math.rint(d) ? String.format("%,d", (long) d) : String.valueOf(d);
    }

    private void cycle(int dir) {
        String cur = rarity();
        int i = (rarities.indexOf(cur) + dir + rarities.size()) % rarities.size();
        picked = rarities.get(i);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(applicable, 0, 0);
        if (!stone.isEmpty()) widgets.addSlot(stone, 22, 0);
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 46, 1);
        widgets.addText(Component.literal(name).withStyle(ChatFormatting.BLUE), 76, 5, SkyUi.textColor(), false);
        if (blacksmith) {
            widgets.add(new SkyUi.TextButton(getDisplayWidth() - SkyUi.TextButton.widthOf("Call"), 20, "Call",
                    "Run /call blacksmith (Abiphone)", () -> {
                var mc = net.minecraft.client.Minecraft.getInstance();
                if (mc.getConnection() == null) return;
                mc.gui.setScreen(null);
                mc.getConnection().sendCommand("call blacksmith");
            }));
        }
        widgets.add(new SkyUi.TextButton(0, 20, 12, () -> "<", "Previous rarity", () -> cycle(-1)));
        widgets.add(new SkyUi.TextButton(80, 20, 12, () -> ">", "Next rarity", () -> cycle(1)));
        widgets.add(new Details());
        if (types != null) widgets.addTooltipText(List.of(Component.literal("Applies to: " + types).withStyle(ChatFormatting.GRAY)),
                0, 0, 44, 18);
    }

    /** Rarity label, cost, stats and ability for the picked rarity (redrawn live). */
    private final class Details extends dev.emi.emi.api.widget.Widget {
        @Override
        public dev.emi.emi.api.widget.Bounds getBounds() {
            return new dev.emi.emi.api.widget.Bounds(0, 36, getDisplayWidth(), getDisplayHeight() - 36);
        }

        @Override
        public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
            var font = net.minecraft.client.Minecraft.getInstance().font;
            String r = rarity();
            Component label = SkyText.parse(color(r) + "§l" + r);
            draw.text(font, label, 14 + (66 - font.width(label)) / 2, 23, 0xFFFFFFFF, true);
            int y = 38;
            Number cost = costs.get(r);
            if (cost != null) {
                draw.text(font, Component.literal("Cost: ").withStyle(ChatFormatting.DARK_GRAY)
                        .append(Component.literal(num(cost) + " coins").withStyle(ChatFormatting.GOLD)), 0, y, 0xFFFFFFFF, false);
                y += 10;
            }
            var st = stats.get(r);
            if (st != null) {
                for (var e : st.entrySet()) {
                    double v = e.getValue().doubleValue();
                    String sign = v >= 0 ? "+" : "";
                    draw.text(font, Component.literal(statName(e.getKey()) + ": ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(sign + num(e.getValue())).withStyle(v >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED)),
                            0, y, 0xFFFFFFFF, false);
                    y += 10;
                }
            }
            String ab = ability.get(r);
            if (ab == null && !ability.isEmpty()) ab = ability.values().iterator().next();
            if (ab != null && !ab.isBlank()) {
                for (var line : font.split(SkyText.parse("§7" + ab), getDisplayWidth())) {
                    draw.text(font, line, 0, y, 0xFFFFFFFF, false);
                    y += 10;
                }
            }
        }
    }
}
