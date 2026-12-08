package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyRecipeDef;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** NPC shop purchase: costs (items and/or coins) → item, sold by the NPC (catalyst). */
public class SkyNpcShopRecipe extends BasicEmiRecipe {

    private final EmiStack npc;
    private final String npcName;

    private SkyNpcShopRecipe(SkyItem npcItem, int index, EmiStack npc, List<EmiIngredient> costs, EmiStack result) {
        super(SkyEmiPlugin.NPC_SHOP, SkyText.recipeId("npc_shop/", npcItem.id() + "_" + index),
                140, 46);
        this.npc = npc;
        this.npcName = SkyText.strip(npcItem.displayName());
        inputs.addAll(costs);
        if (!npc.isEmpty()) catalysts.add(npc);
        outputs.add(result);
    }

    static SkyNpcShopRecipe create(SkyItem npcItem, int index, SkyRecipeDef.NpcShop recipe, SkyItemIndex registry) {
        EmiStack result = SkyStacks.ref(recipe.result(), registry);
        if (result.isEmpty()) return null;
        List<EmiIngredient> costs = new ArrayList<>();
        for (String raw : recipe.costs()) {
            SkyRecipeDef.Ref ref = SkyRecipeDef.Ref.parse(raw);
            if (ref == null) continue;
            String id = ref.id();
            long amount = ref.count();
            EmiStack s = "SKYBLOCK_COIN".equals(id) ? SkyStacks.coins(amount) : SkyStacks.byId(id, amount, registry);
            if (!s.isEmpty()) costs.add(s);
        }
        SkyStacks.coinsLast(costs);
        return new SkyNpcShopRecipe(npcItem, index, SkyStacks.of(npcItem), costs, result);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addText(Component.literal(npcName), 20, 4, SkyUi.textColor(), false);
        if (!npc.isEmpty()) widgets.addSlot(npc, 0, 0).catalyst(true);
        for (int i = 0; i < Math.min(inputs.size(), 5); i++) {
            widgets.addSlot(inputs.get(i), i * 18, 24);
        }
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 92, 25);
        widgets.addSlot(outputs.getFirst(), 118, 24).recipeContext(this);
    }
}
