package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.stack.EmiStack;
import dev.rippanda12.skyemi.emi.SkyEmiPlugin;
import dev.rippanda12.skyemi.emi.SkyEmiState;
import dev.rippanda12.skyemi.emi.SkyInventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EMI keys the player inventory by item type only, so every SkyBlock item sharing a vanilla
 * item (player heads, diamonds, ...) merges into one entry. Replace it with SkyBlock-id keyed
 * amounts from {@link SkyInventory} (sacks, forge, storage via SkyOcean when present).
 */
@Mixin(value = EmiPlayerInventory.class, remap = false)
public class EmiPlayerInventoryMixin {

    @Inject(method = "of", at = @At("RETURN"), require = 1)
    private static void skyemi$skyblockInventory(Player entity, CallbackInfoReturnable<EmiPlayerInventory> cir) {
        if (!SkyEmiState.isLoadedWithData()) return;
        EmiPlayerInventory inv = cir.getReturnValue();
        inv.inventory.clear();
        for (EmiStack cached : SkyInventory.emiStacks(SkyEmiPlugin.indexStacks())) {
            EmiStack stack = cached.copy(); // EMI may change amounts in place
            inv.inventory.merge(stack, stack, (a, b) -> a.setAmount(a.getAmount() + b.getAmount()));
        }
    }
}
