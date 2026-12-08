package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyRecipeDef;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;

/** Barter/trade: one item for another, optionally with a variable cost range. */
public class SkyTradeRecipe extends BasicEmiRecipe {

    private final int min, max;

    private SkyTradeRecipe(SkyItem item, int index, EmiStack in, EmiStack out, int min, int max) {
        super(SkyEmiPlugin.TRADE, SkyText.recipeId("trade/", item.id() + "_" + index), 90, 30);
        inputs.add(in);
        outputs.add(out);
        this.min = min;
        this.max = max;
    }

    static SkyTradeRecipe create(SkyItem item, int index, SkyRecipeDef.Trade recipe, SkyItemIndex registry) {
        EmiStack in = SkyStacks.ref(recipe.cost(), registry);
        if (recipe.min() > 0 && recipe.max() > recipe.min() && !in.isEmpty()) in = in.copy().setAmount(recipe.min());
        SkyRecipeDef.Ref result = SkyRecipeDef.Ref.parse(recipe.result());
        SkyItem outItem = result == null ? null : registry.get(result.id());
        EmiStack out = SkyStacks.of(outItem != null ? outItem : item, result == null ? 1 : result.count());
        if (in.isEmpty() || out.isEmpty()) return null;
        return new SkyTradeRecipe(item, index, in, out, recipe.min(), recipe.max());
    }

    /** Enchanted Emerald trades are Stranded-only: never a recipe-tree default. */
    public boolean stranded() {
        return "ENCHANTED_EMERALD".equals(SkyEmiPlugin.skyblockId(inputs.getFirst().getEmiStacks().getFirst()));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.getFirst(), 0, 0);
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 28, 1);
        widgets.addSlot(outputs.getFirst(), 60, 0).recipeContext(this);
        if (stranded()) widgets.addText(Component.literal("Stranded"), 0, 21, SkyUi.textColor(), false);
        else if (min > 0 && max > min) {
            widgets.addText(Component.literal("Cost: " + min + "–" + max), 0, 21, SkyUi.textColor(), false);
        }
    }
}
