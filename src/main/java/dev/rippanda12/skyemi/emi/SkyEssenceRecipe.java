package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyConstants;
import dev.rippanda12.skyemi.data.SkyRecipeDef;
import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.rippanda12.skyemi.data.SkyStackFactory;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Essence star upgrade: item (n-1 stars) + essence (+ extras) → item (n stars). */
public class SkyEssenceRecipe extends BasicEmiRecipe {

    private static final Map<String, String> ESSENCE_ITEM = Map.of(
            "Wither", "ESSENCE_WITHER", "Undead", "ESSENCE_UNDEAD", "Spider", "ESSENCE_SPIDER",
            "Dragon", "ESSENCE_DRAGON", "Diamond", "ESSENCE_DIAMOND", "Gold", "ESSENCE_GOLD",
            "Ice", "ESSENCE_ICE", "Crimson", "ESSENCE_CRIMSON");

    private final int star;

    private SkyEssenceRecipe(String itemId, int star, List<EmiStack> in, EmiStack out) {
        super(SkyEmiPlugin.ESSENCE, SkyText.recipeId("essence/", itemId + "/" + star), 140, 40);
        this.star = star;
        inputs.addAll(in);
        outputs.add(out);
    }

    static List<EmiRecipe> generateAll(SkyConstants constants, SkyItemIndex items) {
        List<EmiRecipe> out = new ArrayList<>();
        if (constants == null) return out;
        for (var entry : constants.essence().entrySet()) {
            SkyItem item = items.get(entry.getKey());
            if (item == null) continue;
            SkyConstants.Essence data = entry.getValue();
            SkyItem essence = items.get(ESSENCE_ITEM.getOrDefault(data.essenceType(),
                    "ESSENCE_" + data.essenceType().toUpperCase()));
            for (var cost : data.costsPerStar().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
                int star = cost.getKey();
                try {
                    List<EmiStack> in = new ArrayList<>();
                    in.add(new SkyItemEmiStack(tagStar(SkyStackFactory.buildStarred(item, star - 1), star - 1)));
                    if (essence != null) in.add(SkyStacks.of(essence, cost.getValue()));
                    for (String req : data.extraItemsPerStar().getOrDefault(star, List.of())) {
                        SkyRecipeDef.Ref ref = SkyRecipeDef.Ref.parse(req);
                        if (ref == null) continue;
                        in.add("SKYBLOCK_COIN".equals(ref.id())
                                ? SkyStacks.coins(ref.count()) : SkyStacks.ref(req, items));
                    }
                    in.removeIf(EmiStack::isEmpty);
                    SkyStacks.coinsLast(in);
                    out.add(new SkyEssenceRecipe(item.id(), star, in,
                            new SkyItemEmiStack(tagStar(SkyStackFactory.buildStarred(item, star), star))));
                } catch (Exception ignored) {
                }
            }
        }
        return out;
    }

    private static net.minecraft.world.item.ItemStack tagStar(net.minecraft.world.item.ItemStack stack, int star) {
        if (star > 0) {
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                    stack, tag -> tag.putInt(SkyEmiPlugin.STAR_KEY, star));
        }
        return stack;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int i = 0; i < Math.min(inputs.size(), 5); i++) {
            widgets.addSlot(inputs.get(i), i * 18, 0);
        }
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 92, 1);
        widgets.addSlot(outputs.getFirst(), 120, 0).recipeContext(this);
        widgets.addText(Component.literal("Upgrade to " + "✪".repeat(Math.min(star, 5))
                + (star > 5 ? " (+" + (star - 5) + ")" : "")), 0, 24, SkyUi.textColor(), false);
    }
}
