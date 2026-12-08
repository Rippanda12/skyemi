package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Shared recipe-screen helpers: wrapped text, small text buttons, wiki/NPC-nav actions. */
public final class SkyUi {

    public static final int TEXT_COLOR = 0xFF404040;
    private static int textColor = TEXT_COLOR;
    private static Object packsSeen;

    /**
     * Recipe text color: vanilla dark grey, or light grey when the resource packs make EMI's
     * panel dark (average brightness of emi:textures/gui/background.png). Rechecked when packs change.
     */
    public static int textColor() {
        var mc = Minecraft.getInstance();
        Object packs = mc.options.resourcePacks.toString();
        if (packs.equals(packsSeen)) return textColor;
        packsSeen = packs;
        textColor = TEXT_COLOR;
        try {
            var res = mc.getResourceManager().getResource(
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("emi", "textures/gui/background.png"));
            if (res.isPresent()) {
                try (var in = res.get().open(); var img = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                    long sum = 0, n = 0;
                    for (int x = 0; x < img.getWidth(); x++) {
                        for (int y = 0; y < img.getHeight(); y++) {
                            int c = img.getPixel(x, y);
                            if ((c >>> 24) < 128) continue;
                            sum += (c & 0xFF) + ((c >> 8) & 0xFF) + ((c >> 16) & 0xFF);
                            n++;
                        }
                    }
                    if (n > 0 && sum / (3 * n) < 90) textColor = 0xFFD0D0D0;
                }
            }
        } catch (Exception ignored) {
        }
        return textColor;
    }

    private SkyUi() {
    }

    /** Wrapped text measured on first use (font access must stay on the render thread). */
    public static final class Lazy {
        private final List<Component> text;
        private final int width;
        private List<FormattedCharSequence> lines;

        public Lazy(List<Component> text, int width) {
            this.text = text;
            this.width = width;
        }

        public List<FormattedCharSequence> get() {
            if (lines == null) lines = wrap(text, width);
            return lines;
        }

        public int size() {
            return get().size();
        }
    }

    /** Lines wrapped to {@code width} pixels. */
    public static List<FormattedCharSequence> wrap(List<Component> lines, int width) {
        List<FormattedCharSequence> out = new ArrayList<>();
        var font = Minecraft.getInstance().font;
        for (Component line : lines) out.addAll(font.split(line, width));
        return out;
    }

    /** Draws wrapped lines; returns the y below the last line. */
    public static int addWrapped(WidgetHolder widgets, List<FormattedCharSequence> lines, int x, int y) {
        for (FormattedCharSequence line : lines) {
            widgets.addText(line, x, y, textColor(), false);
            y += 10;
        }
        return y;
    }

    /** First wiki URL in an item's NEU info, if any. */
    public static @Nullable String wikiUrl(SkyItem item) {
        if (item.info() == null) return null;
        for (String line : item.info()) {
            if (line != null && line.trim().startsWith("http")) return line.trim();
        }
        return null;
    }

    /** True if the item has a location SkyHanni can navigate to. */
    public static boolean canNavigate(SkyItem item) {
        return (item.x() != 0 || item.y() != 0 || item.z() != 0)
                && FabricLoader.getInstance().isModLoaded("skyhanni");
    }

    public static void openWiki(String url) {
        Minecraft mc = Minecraft.getInstance();
        ConfirmLinkScreen.confirmLinkNow(mc.gui.screen(), url);
    }

    /** SkyHanni waypoint navigation to the item's (NPC's) location. */
    public static void navigate(SkyItem item) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return;
        mc.gui.setScreen(null);
        String name = SkyText.strip(item.displayName())
                .replaceAll("(?i)\\s*\\((npc|rift npc|item)\\)\\s*$", "").trim();
        mc.getConnection().sendCommand(name.isEmpty()
                ? "shnav " + item.x() + " " + item.y() + " " + item.z()
                : "shnav " + name);
    }

    /** Adds Wiki / Nav buttons (whichever apply) at x,y; returns the width used. */
    public static int addInfoButtons(WidgetHolder widgets, SkyItem item, int x, int y) {
        int start = x;
        String url = wikiUrl(item);
        if (url != null) {
            widgets.add(new TextButton(x, y, "Wiki", "Open " + url, () -> openWiki(url)));
            x += TextButton.widthOf("Wiki") + 3;
        }
        if (canNavigate(item)) {
            String where = item.island() != null && !item.island().isBlank() ? " (" + item.island() + ")" : "";
            widgets.add(new TextButton(x, y, "Nav", "Navigate with SkyHanni" + where, () -> navigate(item)));
            x += TextButton.widthOf("Nav") + 3;
        }
        return x - start;
    }

    /** Small vanilla-looking text button. */
    public static final class TextButton extends Widget {
        private static final net.minecraft.resources.Identifier BUTTON = net.minecraft.resources.Identifier.withDefaultNamespace("widget/button");
        private static final net.minecraft.resources.Identifier BUTTON_HOVER = net.minecraft.resources.Identifier.withDefaultNamespace("widget/button_highlighted");
        private final Bounds bounds;
        private final Supplier<String> label;
        private final String tooltip;
        private final Runnable action;

        public TextButton(int x, int y, String label, String tooltip, Runnable action) {
            this(x, y, widthOf(label), () -> label, tooltip, action);
        }

        /** Button with a live label (toggles, counters) and a fixed width. */
        public TextButton(int x, int y, int width, Supplier<String> label, String tooltip, Runnable action) {
            this.bounds = new Bounds(x, y, width, 14);
            this.label = label;
            this.tooltip = tooltip;
            this.action = action;
        }

        static int widthOf(String label) {
            return Minecraft.getInstance().font.width(label) + 8;
        }

        @Override
        public Bounds getBounds() {
            return bounds;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
            int x = bounds.x(), y = bounds.y(), w = bounds.width(), h = bounds.height();
            draw.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                    bounds.contains(mouseX, mouseY) ? BUTTON_HOVER : BUTTON, x, y, w, h);
            var font = Minecraft.getInstance().font;
            String text = label.get();
            draw.text(font, text, x + (w - font.width(text)) / 2, y + 3, 0xFFFFFFFF, true);
        }

        @Override
        public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
            return List.of(ClientTooltipComponent.create(Component.literal(tooltip).getVisualOrderText()));
        }

        @Override
        public boolean mouseClicked(int mouseX, int mouseY, int button) {
            if (button != 0) return false;
            action.run();
            return true;
        }
    }
}
