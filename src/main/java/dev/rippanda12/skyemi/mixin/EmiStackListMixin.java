package dev.rippanda12.skyemi.mixin;

import com.google.common.collect.Lists;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.registry.EmiStackList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SkyBlock-only index. EMI normally fills the index from every registered item and
 * creative tab (needs a world/player and blocks the render thread); we remove all of
 * those anyway, so start empty and let our plugin add the SkyBlock stacks. The
 * hidden-tag check is skipped too: it needs bound tags and never applies to our items.
 */
@Mixin(value = EmiStackList.class, remap = false)
public class EmiStackListMixin {

    @Inject(method = "reload", at = @At("HEAD"), cancellable = true, require = 1)
    private static void skyemi$skyblockOnlyIndex(CallbackInfo ci) {
        EmiStackList.stacks = Lists.<EmiStack>newLinkedList();
        ci.cancel();
    }

    @Inject(method = "isHiddenFromRecipeViewers", at = @At("HEAD"), cancellable = true, require = 1)
    private static void skyemi$notHidden(Object key, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
