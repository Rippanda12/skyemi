package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.screen.EmiScreenManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * EMI computes the craftables list on every inventory open even when no sidebar shows it.
 * With SkyBlock's recipe set that sort takes seconds, so skip it unless a craftables sidebar is visible.
 */
@Mixin(value = EmiScreenManager.class, remap = false)
public abstract class EmiCraftablesSkipMixin {

    @Invoker("hasSidebarVisible")
    private static boolean skyemi$hasSidebarVisible(SidebarType type) {
        throw new AssertionError();
    }

    @Redirect(method = "updateCraftables", require = 0, at = @At(value = "INVOKE",
            target = "Ldev/emi/emi/api/recipe/EmiPlayerInventory;getCraftables()Ljava/util/List;"))
    private static List<EmiIngredient> skyemi$skipCraftables(EmiPlayerInventory inv) {
        if (!skyemi$hasSidebarVisible(SidebarType.CRAFTABLES)) return List.of();
        return inv.getCraftables();
    }
}
