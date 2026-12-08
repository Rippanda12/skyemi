package dev.rippanda12.skyemi.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.EmiRenderHelper;
import dev.emi.emi.bom.BoM;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.rippanda12.skyemi.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Hypixel's craft menus (/viewrecipe, /craft, supercraft) show the result in slot 25 next to a
 * Crafting Table arrow in slot 23. Adds a "Tree" button there that sets the result's SkyBlock
 * recipe as EMI's recipe-tree goal.
 */
public final class SkyCraftTreeButton {
    private static final int ARROW = 23, RESULT = 25;

    private SkyCraftTreeButton() {
    }

    private static final int SIZE = 12;

    public static void init() {
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            var acc = (AbstractContainerScreenAccessor) cs;
            // Drawn after everything else on a fresh stratum so overlays from other mods (SkyHanni) don't cover it.
            ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
                int[] pos = pos(cs, acc);
                if (pos == null) return;
                boolean hover = mx >= pos[0] && my >= pos[1] && mx < pos[0] + SIZE && my < pos[1] + SIZE;
                g.nextStratum();
                EmiDrawContext.wrap(g).drawTexture(EmiRenderHelper.BUTTONS, pos[0], pos[1], SIZE, SIZE,
                        36, hover ? 12 : 0, SIZE, SIZE, 256, 256);
                if (hover) g.setTooltipForNextFrame(mc.font,
                        Component.literal("Set as EMI recipe tree goal"), mx, my);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, ev) -> {
                int[] pos = pos(cs, acc);
                if (pos == null || ev.button() != 0) return true;
                if (ev.x() < pos[0] || ev.y() < pos[1] || ev.x() >= pos[0] + SIZE || ev.y() >= pos[1] + SIZE) return true;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
                addToTree(result(cs));
                return false;
            });
        });
    }

    private static int[] pos(AbstractContainerScreen<?> cs, AbstractContainerScreenAccessor acc) {
        if (result(cs) == null) return null;
        var slot = cs.getMenu().slots.get(RESULT);
        return new int[]{acc.skyemi$leftPos() + slot.x + 20, acc.skyemi$topPos() + slot.y + 2};
    }

    private static ItemStack result(AbstractContainerScreen<?> cs) {
        var slots = cs.getMenu().slots;
        if (slots.size() <= RESULT) return null;
        if (!slots.get(ARROW).getItem().is(Items.CRAFTING_TABLE)) return null;
        ItemStack res = slots.get(RESULT).getItem();
        if (res.isEmpty() || SkyEmiPlugin.skyblockId(EmiStack.of(res)) == null) return null;
        return res;
    }

    private static void addToTree(ItemStack res) {
        if (res == null) return;
        EmiStack stack = EmiStack.of(res.copyWithCount(1));
        var recipes = EmiApi.getRecipeManager().getRecipesByOutput(stack);
        EmiRecipe pick = null;
        for (EmiRecipe r : recipes) {
            if (r.getCategory() == SkyEmiPlugin.CRAFTING && r.supportsRecipeTree()) { pick = r; break; }
        }
        if (pick == null) for (EmiRecipe r : recipes) if (r.supportsRecipeTree()) { pick = r; break; }
        if (pick == null) return;
        BoM.setGoal(pick);
        EmiApi.viewRecipeTree();
    }
}
