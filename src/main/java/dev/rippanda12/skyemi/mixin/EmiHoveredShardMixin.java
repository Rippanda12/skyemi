package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.screen.EmiScreenManager;
import dev.rippanda12.skyemi.emi.SkyEmiPlugin;
import dev.rippanda12.skyemi.emi.SkyItemTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shards in Hypixel's hunting menus (/hb, Attribute Menu, Fusion Box) don't carry the id our
 * index uses, so R/U found nothing. Map them to the index shard by name.
 */
@Mixin(value = EmiScreenManager.class, remap = false)
public class EmiHoveredShardMixin {

    @Inject(method = "getHoveredStack(IIZZ)Ldev/emi/emi/api/stack/EmiStackInteraction;", at = @At("RETURN"), cancellable = true)
    private static void skyemi$shardFromMenu(int mx, int my, boolean notClick, boolean ignore,
                                             CallbackInfoReturnable<EmiStackInteraction> cir) {
        EmiStackInteraction res = cir.getReturnValue();
        if (res == null || res.isEmpty()) return;
        if (!(res.getStack() instanceof EmiStack stack) || stack.isEmpty()) return;
        String id = SkyEmiPlugin.skyblockId(stack);
        var index = SkyEmiPlugin.indexStacks();
        if (id != null && index.containsKey(id)) return;
        String shard = SkyItemTracker.shardId(stack.getItemStack());
        EmiStack mapped = shard == null ? null : index.get(shard);
        if (mapped != null) cir.setReturnValue(new EmiStackInteraction(mapped));
    }
}
