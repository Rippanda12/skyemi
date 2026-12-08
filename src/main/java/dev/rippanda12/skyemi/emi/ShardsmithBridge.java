package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.SkyEmi;
import dev.rippanda12.skyemi.data.SkyConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/** Talks to the separate Shardsmith fusion planner mod (dev.rippanda12.shardsmith) by reflection, if it's installed. */
public final class ShardsmithBridge {

    private ShardsmithBridge() {
    }

    public static boolean available() {
        return FabricLoader.getInstance().isModLoaded("shardsmith");
    }

    /** Gives Shardsmith our item stacks (icons) and inventory counts. Safe to call more than once. */
    public static void install() {
        if (!available()) return;
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> tick());
        try {
            Class<?> c = Class.forName("dev.rippanda12.shardsmith.Shardsmith");
            // Shardsmith keys shards by Bazaar id (SHARD_GROVE); our items use ATTRIBUTE_SHARD_...;1.
            Function<String, ItemStack> items = id -> {
                var s = SkyEmiPlugin.indexStacks().get(toItemId(id));
                return s == null ? ItemStack.EMPTY : s.getItemStack();
            };
            Supplier<Map<String, Long>> inv = () -> {
                Map<String, Long> out = new java.util.HashMap<>();
                SkyInventory.amounts().forEach((k, v) -> out.merge(toBazaarId(k), v, Long::sum));
                return out;
            };
            c.getField("itemProvider").set(null, items);
            c.getField("inventoryProvider").set(null, inv);
            Supplier<Map<String, Long>> syphoned = () -> {
                Map<String, Long> out = new java.util.HashMap<>();
                SkyItemTracker.syphoned().forEach((k, v) -> out.put(toBazaarId(k), v));
                return out;
            };
            c.getField("syphonedProvider").set(null, syphoned);
            java.util.function.Consumer<String> reset = SkyItemTracker::reset;
            c.getField("trackerReset").set(null, reset);
        } catch (Throwable t) {
            SkyEmi.LOGGER.warn("Shardsmith bridge failed", t);
        }
    }

    private static Map<String, String> bazaarToItem, itemToBazaar;

    private static synchronized void mapIds() {
        if (bazaarToItem != null) return;
        var constants = SkyConstants.get();
        if (constants == null) return;
        Map<String, String> b2i = new java.util.HashMap<>(), i2b = new java.util.HashMap<>();
        for (var s : constants.shards().values()) {
            if (s.bazaarName().isEmpty()) continue;
            b2i.put(s.bazaarName(), s.internalName());
            i2b.put(s.internalName(), s.bazaarName());
        }
        bazaarToItem = b2i;
        itemToBazaar = i2b;
    }

    public static String toItemId(String bazaarId) {
        mapIds();
        return bazaarToItem == null ? bazaarId : bazaarToItem.getOrDefault(bazaarId, bazaarId);
    }

    public static String toBazaarId(String itemId) {
        mapIds();
        return itemToBazaar == null ? itemId : itemToBazaar.getOrDefault(itemId, itemId);
    }

    public static void open(String skyblockId) {
        String id = toBazaarId(skyblockId);
        // EMI re-opens the container screen right after "+": open on a later tick.
        pendingOpen = id;
        pendingTicks = 2;
    }

    private static String pendingOpen;
    private static int pendingTicks;

    private static void tick() {
        if (pendingOpen != null && --pendingTicks <= 0) {
            String id = pendingOpen;
            pendingOpen = null;
            openNow(id);
        }
    }

    private static void openNow(String skyblockId) {
        try {
            Class.forName("dev.rippanda12.shardsmith.Shardsmith").getMethod("open", String.class).invoke(null, skyblockId);
        } catch (Throwable t) {
            SkyEmi.LOGGER.warn("Couldn't open Shardsmith", t);
        }
    }
}
