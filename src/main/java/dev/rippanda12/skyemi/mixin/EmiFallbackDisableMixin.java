package dev.rippanda12.skyemi.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hypixel never sends recipes. PF-EMI waits ~10 s for them, then loads bundled vanilla
 * recipes, posts a chat notice and reloads EMI. We want none of that: skip the whole tick.
 */
@Pseudo
@Mixin(targets = "dev.emi.emi.runtime.EmiClientRecipeFallback", remap = false)
public class EmiFallbackDisableMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private static void skyemi$disableFallback(CallbackInfo ci) {
        ci.cancel();
    }
}
