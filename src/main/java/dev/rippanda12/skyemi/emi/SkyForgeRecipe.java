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

import java.util.ArrayList;
import java.util.List;

/** Dwarven Forge recipe: unordered inputs (3 per row), output, and forge time. */
public class SkyForgeRecipe extends BasicEmiRecipe {

    private static final int COLS = 3;
    private final int durationSeconds;
    private final int rows;

    private SkyForgeRecipe(SkyItem item, List<EmiIngredient> in, EmiStack out, int durationSeconds) {
        super(SkyEmiPlugin.FORGE, SkyText.recipeId("forge/", item.id()), 120,
                Math.max(3, (in.size() + COLS - 1) / COLS) * 18 + 12);
        this.inputs.addAll(in);
        this.outputs.add(out);
        this.durationSeconds = durationSeconds;
        this.rows = Math.max(1, (in.size() + COLS - 1) / COLS);
    }

    static @Nullable SkyForgeRecipe create(SkyItem item, SkyRecipeDef.Forge recipe, SkyItemIndex registry) {
        try {
            List<EmiIngredient> in = new ArrayList<>();
            for (String raw : recipe.inputs()) {
                SkyRecipeDef.Ref ref = SkyRecipeDef.Ref.parse(raw);
                if (ref == null) continue;
                SkyItem ingredient = registry.get(ref.id());
                if (ingredient != null) {
                    in.add(SkyStacks.of(ingredient, ref.count()));
                }
            }
            SkyItem out = (recipe.overrideOutputId() != null && registry.get(recipe.overrideOutputId()) != null ? registry.get(recipe.overrideOutputId()) : item);
            int count = Math.max(1, recipe.count());
            return new SkyForgeRecipe(item, in, SkyStacks.of(out, count),
                    recipe.duration());
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int i = 0; i < inputs.size(); i++) {
            widgets.addSlot(inputs.get(i), (i % COLS) * 18, (i / COLS) * 18);
        }
        int midY = Math.max(rows, 3) * 9;
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 60, midY - 8);
        widgets.addSlot(outputs.getFirst(), 92, midY - 13).large(true).recipeContext(this);
        if (durationSeconds > 0) {
            widgets.addText(Component.literal("Forge time: " + formatDuration(durationSeconds)),
                    0, getDisplayHeight() - 9, SkyUi.textColor(), false);
        }
    }

    static String formatDuration(int seconds) {
        int d = seconds / 86400, h = seconds % 86400 / 3600, m = seconds % 3600 / 60, s = seconds % 60;
        StringBuilder sb = new StringBuilder();
        if (d > 0) sb.append(d).append("d ");
        if (h > 0) sb.append(h).append("h ");
        if (m > 0) sb.append(m).append("m ");
        if (s > 0 || sb.isEmpty()) sb.append(s).append("s");
        return sb.toString().trim();
    }
}
