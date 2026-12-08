package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.screen.StackBatcher;
import dev.rippanda12.skyemi.emi.cache.SidebarCache;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the index sidebar is being drawn, cacheable icons go to the texture cache instead. */
@Mixin(value = StackBatcher.class, remap = false)
public class StackBatcherCacheMixin {

    @Inject(method = "render(Ldev/emi/emi/api/stack/EmiIngredient;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIFI)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void skyemi$capture(EmiIngredient ingredient, GuiGraphicsExtractor draw, int x, int y, float delta, int flags, CallbackInfo ci) {
        if (SidebarCache.capture(ingredient, draw, x, y)) ci.cancel();
    }
}
