package dev.rippanda12.skyemi.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int skyemi$leftPos();

    @Accessor("topPos")
    int skyemi$topPos();

    @Accessor("imageWidth")
    int skyemi$imageWidth();

    @Accessor("hoveredSlot")
    net.minecraft.world.inventory.Slot skyemi$getHoveredSlot();
}
