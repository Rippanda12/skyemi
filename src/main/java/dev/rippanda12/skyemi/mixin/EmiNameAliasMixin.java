package dev.rippanda12.skyemi.mixin;

import dev.rippanda12.skyemi.data.SkyAliases;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.search.NameQuery;
import dev.rippanda12.skyemi.emi.SkyEmiPlugin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SkyBlock shorthand in EMI search: "aote" also matches Aspect of the End. */
@Mixin(value = NameQuery.class, remap = false)
public class EmiNameAliasMixin {
    @Unique
    private String skyemi$alias;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void skyemi$alias(String name, CallbackInfo ci) {
        skyemi$alias = SkyAliases.MAP.get(name.toLowerCase());
    }

    @Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private void skyemi$matchAlias(EmiStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (skyemi$alias == null) return;
        String id = SkyEmiPlugin.skyblockId(stack);
        if (id == null) return;
        int semi = id.indexOf(';');
        if ((semi < 0 ? id : id.substring(0, semi)).equals(skyemi$alias)) cir.setReturnValue(true);
    }
}
