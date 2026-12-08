package dev.rippanda12.skyemi.mixin;

import dev.emi.emi.screen.EmiScreenManager;
import dev.emi.emi.search.EmiSearch;
import dev.rippanda12.skyemi.emi.group.SkyGroupIngredient;
import dev.rippanda12.skyemi.emi.group.SkyGroups;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Left-clicking a group slot in a sidebar expands/collapses it instead of opening recipes. */
@Mixin(value = EmiScreenManager.class, remap = false)
public class EmiSidebarGroupClickMixin {

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 1)
    private static void skyemi$toggleGroup(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != 0) return;
        var hovered = EmiScreenManager.getHoveredStack((int) event.x(), (int) event.y(), false);
        if (hovered instanceof EmiScreenManager.SidebarEmiStackInteraction
                && hovered.getStack() instanceof SkyGroupIngredient group) {
            SkyGroups.toggle(group);
            EmiSearch.update();
            cir.setReturnValue(true);
        }
    }
}
