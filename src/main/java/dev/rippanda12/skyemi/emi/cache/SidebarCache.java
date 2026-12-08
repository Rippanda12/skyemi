package dev.rippanda12.skyemi.emi.cache;

import com.mojang.blaze3d.platform.Lighting;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.rippanda12.skyemi.emi.SkyItemEmiStack;
import dev.rippanda12.skyemi.emi.group.SkyGroupIngredient;
import dev.rippanda12.skyemi.mixin.GuiGraphicsExtractorAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Hybrid cache for EMI's index sidebar. Static SkyBlock icons are captured while EMI draws
 * the sidebar and rendered into an off-screen texture (two layers: flat and 3D-lit), which is
 * re-rendered on layout change or every {@link #REFRESH_MS}. Items with enchant glint or
 * animated textures are not captured and keep drawing live every frame.
 */
public final class SidebarCache {

    private static final long REFRESH_MS = 100;

    public record Item(TrackingItemStackRenderState state, int x, int y) {
    }

    private record Slot(SkyItemEmiStack stack, int x, int y) {
    }

    private static boolean capturing;
    private static final List<Slot> pending = new ArrayList<>();
    private static List<Slot> lastLayout = List.of();
    private static long nextRefresh;
    private static int version;
    private static List<Item> flatItems = List.of();
    private static List<Item> litItems = List.of();

    private SidebarCache() {
    }

    public static void register() {
        PictureInPictureRendererRegistry.register(ctx ->
                new SidebarCacheRenderer<>(SidebarCacheState.Flat.class, Lighting.Entry.ITEMS_FLAT));
        PictureInPictureRendererRegistry.register(ctx ->
                new SidebarCacheRenderer<>(SidebarCacheState.Lit.class, Lighting.Entry.ITEMS_3D));
    }

    public static void begin() {
        capturing = true;
        pending.clear();
    }

    /**
     * Called for each sidebar slot. Returns true if the icon was captured (caller skips
     * drawing it); group decorations are still drawn live here.
     */
    public static boolean capture(EmiIngredient ingredient, GuiGraphicsExtractor draw, int x, int y) {
        if (!capturing) return false;
        if (ingredient instanceof SkyItemEmiStack stack) {
            if (!stack.isCacheable()) return false;
            pending.add(new Slot(stack, x, y));
            return true;
        }
        if (ingredient instanceof SkyGroupIngredient group
                && group.getEmiStacks().getFirst() instanceof SkyItemEmiStack icon && icon.isCacheable()) {
            group.renderBackground(draw, x, y);
            pending.add(new Slot(icon, x, y));
            group.renderBadge(draw, x, y);
            return true;
        }
        return false;
    }

    public static void end(GuiGraphicsExtractor draw, int x0, int y0, int x1, int y1) {
        capturing = false;
        if (pending.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now >= nextRefresh || !pending.equals(lastLayout)) {
            rebuild();
            lastLayout = List.copyOf(pending);
            nextRefresh = now + REFRESH_MS;
        }
        var state = ((GuiGraphicsExtractorAccessor) draw).skyemi$guiRenderState();
        if (!flatItems.isEmpty()) {
            state.addPicturesInPictureState(new SidebarCacheState.Flat(x0, y0, x1, y1, flatItems, version));
        }
        if (!litItems.isEmpty()) {
            state.addPicturesInPictureState(new SidebarCacheState.Lit(x0, y0, x1, y1, litItems, version));
        }
    }

    private static void rebuild() {
        Minecraft mc = Minecraft.getInstance();
        List<Item> flat = new ArrayList<>(pending.size());
        List<Item> lit = new ArrayList<>();
        for (Slot slot : pending) {
            TrackingItemStackRenderState rs = new TrackingItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(rs, slot.stack().renderStack(),
                    ItemDisplayContext.GUI, mc.level, mc.player, 0);
            (rs.usesBlockLight() ? lit : flat).add(new Item(rs, slot.x(), slot.y()));
        }
        flatItems = flat;
        litItems = lit;
        version++;
    }
}
