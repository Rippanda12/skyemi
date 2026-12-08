package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyRecipeDef;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Mob drops: the mob (catalyst) and what it drops, each with its drop chance. */
public class SkyDropsRecipe extends BasicEmiRecipe {

    private static final int COLS = 8;
    private final EmiStack mob;
    private final List<String> chances;
    private final SkyUi.Lazy header;

    private SkyDropsRecipe(SkyItem item, EmiStack mob, List<EmiStack> drops, List<String> chances, SkyUi.Lazy header) {
        super(SkyEmiPlugin.DROPS, SkyText.recipeId("drops/", item.id()), COLS * 18, 38);
        this.mob = mob;
        this.chances = chances;
        this.header = header;
        if (!mob.isEmpty()) catalysts.add(mob);
        outputs.addAll(drops);
    }

    static SkyDropsRecipe create(SkyItem item, SkyRecipeDef.Drops recipe, SkyItemIndex registry) {
        List<EmiStack> drops = new ArrayList<>();
        List<String> chances = new ArrayList<>();
        for (SkyRecipeDef.Drops.Drop drop : recipe.drops()) {
            EmiStack s = SkyStacks.ref(drop.id(), registry);
            if (s.isEmpty()) continue;
            drops.add(s);
            chances.add(drop.chance() == null ? "" : drop.chance());
        }
        if (drops.isEmpty()) return null;
        List<Component> header = new ArrayList<>();
        String name = recipe.name() != null && !recipe.name().isBlank()
                ? SkyText.strip(recipe.name()) : SkyText.strip(item.displayName());
        header.add(Component.literal(name + (recipe.level() > 0 ? " (Lv " + recipe.level() + ")" : "")));
        List<String> stats = new ArrayList<>();
        String hp = SkyStacks.loreValue(item.lore(), "Health");
        if (!hp.isEmpty()) stats.add("HP " + hp);
        if (recipe.combatXp() > 0) stats.add("Combat XP " + recipe.combatXp());
        if (recipe.coins() > 0) stats.add("Coins " + recipe.coins());
        if (!stats.isEmpty()) header.add(Component.literal(String.join("  ", stats)).withStyle(ChatFormatting.DARK_GRAY));
        return new SkyDropsRecipe(item, SkyStacks.of(item), drops, chances, new SkyUi.Lazy(header, COLS * 18 - 20));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        int y = 0;
        y = SkyUi.addWrapped(widgets, header.get(), 20, y);
        if (!mob.isEmpty()) widgets.addSlot(mob, 0, 0).catalyst(true);
        int top = Math.max(y, 20);
        for (int i = 0; i < outputs.size(); i++) {
            var slot = widgets.addSlot(outputs.get(i), (i % COLS) * 18, top + (i / COLS) * 18).recipeContext(this);
            String chance = chances.get(i);
            if (!chance.isEmpty()) {
                slot.appendTooltip(Component.literal("Drop chance: " + chance).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    @Override
    public int getDisplayHeight() {
        return Math.max(20, header.size() * 10) + Math.max(1, (outputs.size() + COLS - 1) / COLS) * 18;
    }
}
