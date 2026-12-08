package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyRecipeDef;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.rippanda12.skyemi.data.SkyStackFactory;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** A NEU 3x3 crafting recipe. Slots A1..C3 map row-major to the grid. */
public class SkyCraftingRecipe extends BasicEmiRecipe {

    private static final Map<String, Integer> SLOT_INDEX = Map.of(
            "A1", 0, "A2", 1, "A3", 2,
            "B1", 3, "B2", 4, "B3", 5,
            "C1", 6, "C2", 7, "C3", 8);

    private final EmiIngredient[] grid;
    private final @Nullable String craftText;

    private SkyCraftingRecipe(SkyItem item, EmiIngredient[] grid, EmiStack output) {
        super(SkyEmiPlugin.CRAFTING, SkyText.recipeId("crafting/", item.id()), 118, 54);
        this.grid = grid;
        this.craftText = item.craftText() == null || item.craftText().isBlank() ? null : item.craftText();
        for (EmiIngredient in : grid) {
            if (!in.isEmpty()) inputs.add(in);
        }
        outputs.add(output);
    }

    static @Nullable SkyCraftingRecipe create(SkyItem item, SkyRecipeDef.Crafting recipe, SkyItemIndex registry) {
        try {
            EmiIngredient[] grid = new EmiIngredient[9];
            java.util.Arrays.fill(grid, EmiStack.EMPTY);
            for (var e : recipe.grid().entrySet()) {
                Integer idx = SLOT_INDEX.get(e.getKey());
                if (idx == null) continue;
                SkyRecipeDef.Ref ref = SkyRecipeDef.Ref.parse(e.getValue());
                if (ref == null) continue;
                SkyItem in = registry.get(ref.id());
                if (in != null) grid[idx] = SkyStacks.of(in, ref.count());
            }
            SkyItem out = (recipe.overrideOutputId() != null && registry.get(recipe.overrideOutputId()) != null ? registry.get(recipe.overrideOutputId()) : item);
            int count = Math.max(1, recipe.count());
            return new SkyCraftingRecipe(item, grid, SkyStacks.of(out, count));
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int i = 0; i < 9; i++) {
            widgets.addSlot(grid[i], (i % 3) * 18, (i / 3) * 18);
        }
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 60, 18);
        widgets.addSlot(outputs.getFirst(), 92, 14).large(true).recipeContext(this);
        if (craftText != null) {
            widgets.addText(Component.literal("!"), 82, 14, 0xFFFF5555, true);
            widgets.addTooltipText(List.of(Component.literal(craftText)), 58, 14, 30, 24);
        }
    }
}
