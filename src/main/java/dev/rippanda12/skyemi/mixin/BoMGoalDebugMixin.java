package dev.rippanda12.skyemi.mixin;

import dev.rippanda12.skyemi.SkyEmi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.bom.BoM;
import dev.rippanda12.skyemi.emi.SkyEmiPlugin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Temporary diagnostic: log how each input of a new recipe-tree goal resolves. */
@Mixin(value = BoM.class, remap = false)
public class BoMGoalDebugMixin {

    @Inject(method = "setGoal", at = @At("RETURN"), require = 1)
    private static void skyemi$logGoal(EmiRecipe recipe, CallbackInfo ci) {
        StringBuilder sb = new StringBuilder("[tree] goal ").append(recipe.getId())
                .append(" (").append(recipe.getClass().getSimpleName()).append("):");
        for (EmiIngredient in : recipe.getInputs()) {
            for (EmiStack s : in.getEmiStacks()) {
                EmiRecipe r = BoM.getRecipe(s);
                sb.append("\n  ").append(SkyEmiPlugin.skyblockId(s)).append(" x").append(s.getAmount())
                        .append(" [").append(s.getClass().getSimpleName()).append("] -> ")
                        .append(r == null ? "NO DEFAULT" : String.valueOf(r.getId()));
            }
        }
        sb.append("\n  defaults=").append(BoM.defaultRecipes.size())
                .append(" tree=").append(BoM.tree != null && BoM.tree.goal != null);
        SkyEmi.LOGGER.info(sb.toString());
    }
}
