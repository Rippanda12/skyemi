package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.screen.EmiScreenBase;
import dev.emi.emi.screen.EmiScreenManager;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hypixel's craft menu is a double chest with a crafting table in its 24th slot. EMI's
 * container slot highlights (recipe-tree / search) are meaningless there, so skip them.
 */
@Mixin(value = EmiScreenManager.class, remap = false)
public class EmiSlotOverlayMixin {

    @Inject(method = "renderSlotOverlays", at = @At("HEAD"), cancellable = true, require = 1)
    private static void skyemi$skipCraftMenu(EmiDrawContext context, int mouseX, int mouseY, float delta,
                                             EmiScreenBase base, CallbackInfo ci) {
        if (base.screen() instanceof AbstractContainerScreen<?> screen
                && screen.getMenu() instanceof ChestMenu chest
                && chest.getRowCount() == 6
                && chest.slots.size() > 23
                && chest.slots.get(23).getItem().is(Items.CRAFTING_TABLE)) {
            ci.cancel();
        }
    }
}
