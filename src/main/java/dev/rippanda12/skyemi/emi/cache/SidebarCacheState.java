package dev.rippanda12.skyemi.emi.cache;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One cached layer of the EMI index: a rectangle whose items are drawn into an off-screen
 * texture and blitted each frame. {@code version} changes when the texture must be redrawn.
 * Two concrete classes exist because a texture gets one lighting setup: flat items vs 3D blocks.
 */
public sealed interface SidebarCacheState extends PictureInPictureRenderState
        permits SidebarCacheState.Flat, SidebarCacheState.Lit {

    List<SidebarCache.Item> items();

    int version();

    @Override
    default float scale() {
        return 16f;
    }

    @Override
    default @Nullable ScreenRectangle scissorArea() {
        return null;
    }

    @Override
    default ScreenRectangle bounds() {
        return PictureInPictureRenderState.getBounds(x0(), y0(), x1(), y1(), null);
    }

    record Flat(int x0, int y0, int x1, int y1, List<SidebarCache.Item> items, int version)
            implements SidebarCacheState {
    }

    record Lit(int x0, int y0, int x1, int y1, List<SidebarCache.Item> items, int version)
            implements SidebarCacheState {
    }
}
