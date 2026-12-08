package dev.rippanda12.skyemi.emi.cache;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Draws a whole cached index layer into one texture, the same way vanilla's
 * OversizedItemRenderer draws a single item. Re-renders only when the state's version
 * changes (layout change or timed refresh); otherwise the existing texture is blitted.
 */
public class SidebarCacheRenderer<T extends SidebarCacheState> extends PictureInPictureRenderer<T> {

    private final Class<T> stateClass;
    private final Lighting.Entry lighting;
    private int renderedVersion = -1;

    public SidebarCacheRenderer(Class<T> stateClass, Lighting.Entry lighting) {
        this.stateClass = stateClass;
        this.lighting = lighting;
    }

    @Override
    public Class<T> getRenderStateClass() {
        return stateClass;
    }

    @Override
    protected boolean textureIsReadyToBlit(T state) {
        return state.version() == renderedVersion;
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2f;
    }

    @Override
    protected void renderToTexture(T state, PoseStack pose, SubmitNodeCollector collector) {
        renderedVersion = state.version();
        Minecraft.getInstance().gameRenderer.lighting().setupFor(lighting);
        float cx = (state.x0() + state.x1()) / 2f;
        float cy = (state.y0() + state.y1()) / 2f;
        for (SidebarCache.Item item : state.items()) {
            pose.pushPose();
            pose.scale(1f, -1f, -1f);
            pose.translate((item.x() + 8 - cx) / 16f, (cy - (item.y() + 8)) / 16f, 0f);
            item.state().submit(pose, collector, 15728880, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    @Override
    protected String getTextureLabel() {
        return "skyemi sidebar cache";
    }
}
