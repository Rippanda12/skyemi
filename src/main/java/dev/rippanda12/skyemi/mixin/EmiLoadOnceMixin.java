package dev.rippanda12.skyemi.mixin;

import dev.rippanda12.skyemi.SkyEmi;
import dev.emi.emi.runtime.EmiReloadManager;
import dev.rippanda12.skyemi.emi.SkyEmiState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * This instance only plays SkyBlock, and our recipes don't depend on the server.
 * Once EMI has loaded with SkyBlock data, ignore every server-driven clear/reload
 * (lobby switches, server transfers, disconnects). Data updates apply on game restart.
 * Explicit reloads (resource reload, EMI's own reload button) still go through.
 */
@Mixin(value = EmiReloadManager.class, remap = false)
public class EmiLoadOnceMixin {

    @Inject(method = {"clear", "reloadTags", "reloadRecipes"}, at = @At("HEAD"), cancellable = true, require = 3)
    private static void skyemi$ignoreServerReloads(CallbackInfo ci) {
        if (SkyEmiState.ownsReload() && !SkyEmiState.recovering()) {
            ci.cancel();
        }
    }

    /**
     * A reload requested while our own load is still running (e.g. the server resource pack
     * applied on join) would restart it; if the world is briefly gone at that moment EMI gives
     * up with empty data. Ignore it: the running load already has everything.
     */
    @Inject(method = "reload", at = @At("HEAD"), cancellable = true, require = 1)
    private static void skyemi$noRestartWhileLoading(CallbackInfo ci) {
        if (SkyEmiState.ownsReload() && !SkyEmiState.recovering() && SkyEmiState.reloadThreadAlive()) {
            ci.cancel();
            return;
        }
        // Resource pack changes don't affect SkyBlock recipes: skip EMI's reload after them
        // (EMI's own reload button still works).
        if (SkyEmiState.isLoadedWithData() && !SkyEmiState.recovering() && fromResourceReload()) {
            SkyEmi.LOGGER.info("Skipping EMI reload after resource reload");
            ci.cancel();
        }
    }

    private static boolean fromResourceReload() {
        for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
            if (e.getClassName().equals("net.minecraft.client.Minecraft") && e.getMethodName().contains("reloadResources")) return true;
        }
        return false;
    }
}
