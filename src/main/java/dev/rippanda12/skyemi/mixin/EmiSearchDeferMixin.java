package dev.rippanda12.skyemi.mixin;

import dev.rippanda12.skyemi.SkyEmi;
import dev.emi.emi.search.EmiSearch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bakes EMI's search index on its own thread so the reload finishes (and recipes work) without
 * waiting ~3 s for every stack's tooltip. bake() builds into locals and assigns at the end, so
 * searches before then just use the previous index. Idea from EMI Accelerator (Forge 1.20.1).
 */
@Mixin(value = EmiSearch.class, remap = false)
public class EmiSearchDeferMixin {

    private static final ThreadLocal<Boolean> SKYEMI_DEFERRED = ThreadLocal.withInitial(() -> false);

    @Inject(method = "bake", at = @At("HEAD"), cancellable = true, require = 1)
    private static void skyemi$defer(CallbackInfo ci) {
        if (SKYEMI_DEFERRED.get()) return;
        ci.cancel();
        Thread t = new Thread(() -> {
            SKYEMI_DEFERRED.set(true);
            long start = System.currentTimeMillis();
            try {
                EmiSearch.bake();
                EmiSearch.update();
                SkyEmi.LOGGER.info("[EMI] Baked search in background in {}ms",
                        System.currentTimeMillis() - start);
            } catch (Throwable e) {
                SkyEmi.LOGGER.error("Background search bake failed", e);
            }
        }, "SkyEMI search bake");
        t.setDaemon(true);
        t.start();
    }
}
