package dev.rippanda12.skyemi.mixin;

import dev.rippanda12.skyemi.SkyEmi;
import dev.emi.emi.runtime.EmiReloadManager;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Logs how long each EMI reload step took ("[EMI timing] Baking recipes: 3928ms"). */
@Mixin(value = EmiReloadManager.class, remap = false)
public class EmiReloadTimingMixin {

    private static String skyemi$lastStep;
    private static long skyemi$lastAt;

    @Inject(method = "step(Lnet/minecraft/network/chat/Component;J)V", at = @At("HEAD"), require = 0)
    private static void skyemi$time(Component text, long worry, CallbackInfo ci) {
        long now = System.currentTimeMillis();
        if (skyemi$lastStep != null && now - skyemi$lastAt >= 50) {
            SkyEmi.LOGGER.info("[EMI timing] {}: {}ms", skyemi$lastStep, now - skyemi$lastAt);
        }
        skyemi$lastStep = text.getString();
        skyemi$lastAt = now;
    }
}
