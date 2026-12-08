package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.config.SidebarType;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.screen.EmiScreenManager;
import dev.rippanda12.skyemi.emi.cache.SidebarCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Brackets the index sidebar's slot loop so its static icons can be captured into the cache. */
@Mixin(value = EmiScreenManager.ScreenSpace.class, remap = false)
public class EmiSidebarCacheMixin {

    @Inject(method = "render", at = @At("HEAD"), require = 1)
    private void skyemi$beginCapture(EmiDrawContext context, int mouseX, int mouseY, float delta, int startIndex, CallbackInfo ci) {
        if (((EmiScreenManager.ScreenSpace) (Object) this).getType() == SidebarType.INDEX) {
            SidebarCache.begin();
        }
    }

    @Inject(method = "render", at = @At("RETURN"), require = 1)
    private void skyemi$endCapture(EmiDrawContext context, int mouseX, int mouseY, float delta, int startIndex, CallbackInfo ci) {
        EmiScreenManager.ScreenSpace self = (EmiScreenManager.ScreenSpace) (Object) this;
        if (self.getType() == SidebarType.INDEX) {
            SidebarCache.end(context.raw(), self.tx, self.ty, self.tx + self.tw * 18, self.ty + self.th * 18);
        }
    }
}
