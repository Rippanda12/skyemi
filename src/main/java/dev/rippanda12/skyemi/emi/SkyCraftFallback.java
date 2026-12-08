package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyIds;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Many vanilla items (paper, wooden tools…) have no /viewrecipe page: Hypixel answers
 * "Invalid recipe 'PAPER'". Then we close the menu, /gfs the missing ingredients from sacks
 * and open /craft. Ids seen invalid are remembered for the session and skip /viewrecipe.
 */
public final class SkyCraftFallback {
    private SkyCraftFallback() {
    }

    private static final Pattern INVALID = Pattern.compile("^Invalid recipe '([^']+)'");
    private static final long WAIT_MS = 5000;
    private static final int GAP_TICKS = 12;

    private static final Set<String> invalid = new HashSet<>();
    private static String pendingId;
    private static Map<String, Long> pendingNeeds;
    private static long pendingAt;
    private static final ArrayDeque<String> queue = new ArrayDeque<>();
    private static int cooldown;

    public static void init() {
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) onChat(msg); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (cooldown > 0) { cooldown--; return; }
            if (queue.isEmpty() || mc.getConnection() == null) return;
            mc.getConnection().sendCommand(queue.poll());
            cooldown = GAP_TICKS;
        });
    }

    /** Runs /viewrecipe, or goes straight to gfs + /craft for ids known to have no recipe page. */
    public static void view(String viewId, EmiRecipe recipe, long batches) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return;
        Map<String, Long> needs = needs(recipe, batches);
        if (invalid.contains(viewId)) {
            craft(needs);
            return;
        }
        pendingId = viewId;
        pendingNeeds = needs;
        pendingAt = System.currentTimeMillis();
        mc.getConnection().sendCommand("viewrecipe " + viewId);
    }

    private static void onChat(Component msg) {
        if (pendingId == null) return;
        if (System.currentTimeMillis() - pendingAt > WAIT_MS) {
            pendingId = null;
            return;
        }
        var m = INVALID.matcher(msg.getString().strip());
        if (!m.find() || !m.group(1).equalsIgnoreCase(pendingId)) return;
        invalid.add(pendingId);
        Map<String, Long> needs = pendingNeeds;
        pendingId = null;
        craft(needs);
    }

    private static void craft(Map<String, Long> needs) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
        mc.gui.setScreen(null);
        Map<String, Long> have = inventory(mc);
        for (var e : needs.entrySet()) {
            long missing = e.getValue() - have.getOrDefault(e.getKey(), 0L);
            if (missing > 0) queue.add("gfs " + e.getKey() + " " + missing);
        }
        queue.add("craft");
    }

    private static Map<String, Long> needs(EmiRecipe recipe, long batches) {
        Map<String, Long> out = new LinkedHashMap<>();
        for (EmiIngredient ing : recipe.getInputs()) {
            if (ing.isEmpty() || SkyStacks.isCoins(ing)) continue;
            var stacks = ing.getEmiStacks();
            if (stacks.isEmpty()) continue;
            String id = SkyEmiPlugin.skyblockId(stacks.getFirst());
            if (id == null) continue;
            out.merge(id, ing.getAmount() * batches, Long::sum);
        }
        return out;
    }

    private static Map<String, Long> inventory(Minecraft mc) {
        Map<String, Long> have = new LinkedHashMap<>();
        if (mc.player == null) return have;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) {
            var st = inv.getItem(i);
            if (st.isEmpty()) continue;
            String id = SkyIds.of(st);
            if (id != null) have.merge(id, (long) st.getCount(), Long::sum);
        }
        return have;
    }
}
