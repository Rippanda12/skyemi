package dev.rippanda12.skyemi.mixin;

import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EMI's reload silently aborts when no recipe map exists, which is always the case on
 * Hypixel (PF-EMI's vanilla fallback is disabled by {@link EmiFallbackDisableMixin}).
 * Report an empty map instead so EMI loads with only our SkyBlock recipes.
 */
@Mixin(targets = "dev.emi.emi.EmiPort", remap = false)
public class EmiEmptyRecipeMapMixin {

    @Inject(method = "getRecipeMap", at = @At("RETURN"), cancellable = true, require = 1)
    private static void skyemi$emptyInsteadOfNull(CallbackInfoReturnable<RecipeMap> cir) {
        if (cir.getReturnValue() == null) cir.setReturnValue(RecipeMap.EMPTY);
    }
}
