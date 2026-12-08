package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.search.TagQuery;
import dev.rippanda12.skyemi.emi.SkyEmiPlugin;
import dev.rippanda12.skyemi.emi.SkyTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** "#tag" in EMI search matches SkyBlock tags ({@link SkyTags}) instead of vanilla item tags. */
@Mixin(value = TagQuery.class, remap = false)
public class EmiTagQueryMixin {
    @Unique
    private String skyemi$query;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void skyemi$remember(String name, CallbackInfo ci) {
        skyemi$query = name;
    }

    @Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private void skyemi$skyblockTags(EmiStack stack, CallbackInfoReturnable<Boolean> cir) {
        String id = SkyEmiPlugin.skyblockId(stack);
        if (id != null) cir.setReturnValue(SkyTags.matches(id, skyemi$query));
    }
}
