package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyIds;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.List;

/**
 * Drives EMI's own "+" (fill) button for SkyBlock recipes: instead of moving items,
 * it runs Hypixel's /viewrecipe for the output, which opens the in-game craft menu.
 */
public class ViewRecipeHandler<T extends AbstractContainerMenu> implements EmiRecipeHandler<T> {

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<T> screen) {
        return new EmiPlayerInventory(List.of());
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return viewId(recipe) != null;
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<T> context) {
        return true;
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
        String id = viewId(recipe);
        Minecraft mc = Minecraft.getInstance();
        if (id == null || mc.getConnection() == null) return false;
        SkyCraftFallback.view(id, recipe, fusionsNeeded(recipe));
        return true;
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(EmiRecipe recipe, EmiCraftContext<T> context) {
        return List.of(ClientTooltipComponent.create(
                Component.literal("Open in SkyBlock (/viewrecipe " + viewId(recipe) + ")").getVisualOrderText()));
    }

    /** Batches (crafts) this step needs in EMI's current recipe tree (1 if it isn't in the tree). */
    private static long fusionsNeeded(EmiRecipe recipe) {
        var tree = dev.emi.emi.bom.BoM.tree;
        if (tree == null || tree.goal == null) return 1;
        String outId = SkyEmiPlugin.skyblockId(recipe.getOutputs().getFirst());
        long[] best = {0};
        java.util.ArrayDeque<dev.emi.emi.bom.MaterialNode> q = new java.util.ArrayDeque<>(List.of(tree.goal));
        while (!q.isEmpty()) {
            var n = q.poll();
            if (n.recipe != null && outId != null && outId.equals(SkyEmiPlugin.skyblockId(n.recipe.getOutputs().getFirst()))) {
                best[0] += n == tree.goal ? tree.batches : n.neededBatches;
            }
            if (n.children != null) q.addAll(n.children);
        }
        return Math.max(1, best[0]);
    }

    private static String viewId(EmiRecipe recipe) {
        if (recipe.getCategory() != SkyEmiPlugin.CRAFTING) {
            return null;
        }
        List<EmiStack> outputs = recipe.getOutputs();
        if (outputs.isEmpty()) return null;
        return SkyIds.viewRecipeId(outputs.getFirst().getItemStack());
    }
}
