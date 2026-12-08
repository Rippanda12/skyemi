package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.SkyEmi;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyIds;
import dev.emi.emi.api.EmiApi;
import dev.rippanda12.skyemi.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.lwjgl.glfw.GLFW;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** F1 over any SkyBlock item (EMI panels, recipes, or inventory slots) opens its wiki page. */
public final class SkyWikiKey {

    private SkyWikiKey() {
    }

    public static void init() {
        // BEFORE_INIT so this runs ahead of Skyblocker's F1 wiki lookup, which eats F1 even when it finds nothing.
        ScreenEvents.BEFORE_INIT.register((mc, screen, w, h) ->
                ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                    if (event.key() == GLFW.GLFW_KEY_U || event.key() == GLFW.GLFW_KEY_R) {
                        petXp(s);
                        return true;
                    }
                    if (event.key() != GLFW.GLFW_KEY_F1) return true;
                    String id = hoveredId(s);
                    if (id == null) return true;
                    open(id);
                    return false;
                }));
    }

    private static String hoveredId(net.minecraft.client.gui.screens.Screen screen) {
        try {
            var hovered = EmiApi.getHoveredStack(true);
            if (hovered != null && !hovered.isEmpty()) {
                for (var st : hovered.getStack().getEmiStacks()) {
                    String id = SkyEmiPlugin.skyblockId(st);
                    if (id != null) return id;
                }
            }
        } catch (Throwable ignored) {
        }
        if (screen instanceof AbstractContainerScreen<?> cs) {
            var slot = ((AbstractContainerScreenAccessor) cs).skyemi$getHoveredSlot();
            if (slot != null && slot.hasItem()) return SkyIds.of(slot.getItem());
        }
        return null;
    }

    private static final java.util.regex.Pattern TOTAL_XP = java.util.regex.Pattern.compile("▸ ([\\d,]+) XP");
    private static final java.util.regex.Pattern LVL = java.util.regex.Pattern.compile("\\[Lvl (\\d+)]");

    /** U/R on a pet in an inventory: hand its total XP to the Kat recipes so levels carry over. */
    private static void petXp(net.minecraft.client.gui.screens.Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
        var slot = ((AbstractContainerScreenAccessor) cs).skyemi$getHoveredSlot();
        if (slot == null || !slot.hasItem()) return;
        var stack = slot.getItem();
        try {
            var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            if (data != null) {
                var info = data.copyTag().getString("petInfo").orElse(null);
                if (info != null) {
                    var o = com.google.gson.JsonParser.parseString(info).getAsJsonObject();
                    if (o.has("exp")) {
                        SkyKatRecipe.setPetXp((long) o.get("exp").getAsDouble());
                        return;
                    }
                }
            }
            var lore = stack.get(net.minecraft.core.component.DataComponents.LORE);
            if (lore != null) {
                for (var line : lore.lines()) {
                    var m = TOTAL_XP.matcher(line.getString());
                    if (m.find()) {
                        SkyKatRecipe.setPetXp(Long.parseLong(m.group(1).replace(",", "")));
                        return;
                    }
                }
            }
            var m = LVL.matcher(stack.getHoverName().getString());
            String id = SkyIds.of(stack);
            if (m.find() && id != null) {
                int tier = Math.max(0, SkyIds.levelSuffix(id));
                SkyKatRecipe.setPetXp(SkyPetXp.xpFor(tier, Integer.parseInt(m.group(1))));
            }
        } catch (Throwable ignored) {
        }
    }

    private static void open(String id) {
        var reg = dev.rippanda12.skyemi.data.SkyData.items();
        SkyItem item = reg == null ? null : reg.get(id);
        String url = item == null ? null : SkyUi.wikiUrl(item);
        if (url == null) {
            String q = item != null ? SkyText.strip(item.displayName()) : id;
            url = "https://hypixelskyblock.minecraft.wiki/w/Special:Search?search=" + URLEncoder.encode(q, StandardCharsets.UTF_8);
        }
        net.minecraft.util.Util.getPlatform().openUri(url);
    }
}
