package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ItemEmiStack;
import dev.rippanda12.skyemi.emi.SkyEmiPlugin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EmiStack hashes by item type only, so all ~9000 SkyBlock items built on a handful of
 * vanilla items (player heads, ...) land in the same hash bucket and every EMI map lookup
 * degrades to a linear scan. Equality already compares SkyBlock ids (our default comparison),
 * so hashing by SkyBlock id too stays consistent and spreads them out.
 */
@Mixin(value = EmiStack.class, remap = false)
public class EmiStackHashMixin {

    @Inject(method = "hashCode", at = @At("HEAD"), cancellable = true, require = 1)
    private void skyemi$hashBySkyblockId(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof ItemEmiStack stack) {
            String id = SkyEmiPlugin.skyblockId(stack);
            if (id != null) cir.setReturnValue(stack.getKey().hashCode() * 31 + id.hashCode());
        }
    }
}
