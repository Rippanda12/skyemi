package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.SkyEmi;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Garden visitor bonus rewards, parsed from the wiki's "Garden Visitors/List" (bundled visitors.json). */
public class SkyVisitorRecipe extends BasicEmiRecipe {

    /** Rare rewards any visitor can give (wiki "Other Rewards"), as chance strings. */
    private static final String[][] ANY_VISITOR = {
            {"Hypercharge Chip", "3%"}, {"Quickdraw Chip", "3%"}, {"Flowering Bouquet", "2%"},
            {"Overgrown Grass", "0.1%"}, {"Green Bandana", "0.4% (Rare+)"}, {"Fruit Bowl", "0.2%"},
            {"Copper Dye", "0.001-0.2% by rarity"}, {"Visitors' Gratitude", "when charmed"}};

    private final EmiStack npc;
    private final String title;
    private final SkyUi.Lazy note;
    private final List<String> chances;

    private SkyVisitorRecipe(String id, String title, EmiStack npc, List<EmiStack> rewards, List<String> chances, String note) {
        super(SkyEmiPlugin.VISITOR, SkyText.recipeId("visitor/", id), 160,
                22 + 18 * ((Math.max(1, rewards.size()) + 5) / 6) + (note.isEmpty() ? 0 : 10 * (note.length() / 30 + 1)));
        this.npc = npc;
        this.title = title;
        this.chances = chances;
        this.note = new SkyUi.Lazy(note.isEmpty() ? List.of() : List.of(Component.literal(note).withStyle(ChatFormatting.DARK_GRAY)), 160);
        if (!npc.isEmpty()) inputs.add(npc);
        outputs.addAll(rewards);
    }

    static List<EmiRecipe> generateAll(SkyItemIndex items) {
        List<EmiRecipe> out = new ArrayList<>();
        Map<String, SkyItem> byName = new HashMap<>();
        for (SkyItem item : items.all()) {
            if (item.displayName() == null || item.id().endsWith("_NPC")) continue;
            byName.putIfAbsent(SkyText.strip(item.displayName()).trim().toLowerCase(Locale.ROOT), item);
        }
        JsonArray arr;
        try (var in = SkyVisitorRecipe.class.getResourceAsStream("/assets/skyemi/visitors.json")) {
            if (in == null) return out;
            arr = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
        } catch (Exception e) {
            SkyEmi.LOGGER.warn("Couldn't read visitors.json", e);
            return out;
        }
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            String name = o.get("npc").getAsString();
            List<EmiStack> rewards = new ArrayList<>();
            for (JsonElement b : o.getAsJsonArray("bonus")) {
                SkyItem it = byName.get(b.getAsJsonObject().get("name").getAsString().trim().toLowerCase(Locale.ROOT));
                long amt = 1;
                try {
                    amt = Long.parseLong(b.getAsJsonObject().get("amount").getAsString().replace(",", ""));
                } catch (NumberFormatException ignored) {
                }
                EmiStack s = SkyStacks.of(it, amt);
                if (!s.isEmpty()) rewards.add(s);
            }
            String note = o.get("note").getAsString();
            if (rewards.isEmpty() && note.isEmpty()) continue;
            String key = name.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
            EmiStack npc = SkyStacks.byId(key + "_NPC", 1, items);
            String rarity = o.get("rarity").getAsString();
            out.add(new SkyVisitorRecipe(key.toLowerCase(Locale.ROOT), name + " (" + rarity.charAt(0) + rarity.substring(1).toLowerCase() + ")",
                    npc, rewards, List.of(), note));
        }
        List<EmiStack> rare = new ArrayList<>();
        List<String> chances = new ArrayList<>();
        for (String[] r : ANY_VISITOR) {
            EmiStack s = SkyStacks.of(byName.get(r[0].toLowerCase(Locale.ROOT)), 1);
            if (s.isEmpty()) continue;
            rare.add(s);
            chances.add(r[1]);
        }
        if (!rare.isEmpty()) out.add(new SkyVisitorRecipe("any", "Any visitor (rare)", EmiStack.EMPTY, rare, chances, ""));
        return out;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        int x = 0;
        if (!npc.isEmpty()) {
            widgets.addSlot(npc, 0, 0);
            x = 22;
        }
        widgets.addText(Component.literal(title), x, 5, SkyUi.textColor(), false);
        int y = 22;
        for (int i = 0; i < outputs.size(); i++) {
            var slot = widgets.addSlot(outputs.get(i), (i % 6) * 18, y + (i / 6) * 18).recipeContext(this);
            if (i < chances.size()) {
                String c = chances.get(i);
                slot.appendTooltip(() -> net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent.create(
                        Component.literal("Chance: " + c).withStyle(ChatFormatting.GOLD).getVisualOrderText()));
            }
        }
        y += 18 * ((Math.max(1, outputs.size()) + 5) / 6);
        SkyUi.addWrapped(widgets, note.get(), 0, y);
    }
}
