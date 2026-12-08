package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.rippanda12.skyemi.emi.group.SkyGroups;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Collapse family groups in every finished search/index result. */
@Mixin(targets = "dev.emi.emi.search.EmiSearch", remap = false)
public class EmiSearchGroupMixin {

    @ModifyVariable(method = "apply", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1)
    private static List<? extends EmiIngredient> skyemi$collapseGroups(List<? extends EmiIngredient> stacks) {
        return SkyGroups.collapse(stacks);
    }
}
