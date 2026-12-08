package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyIds;
import dev.emi.emi.api.stack.EmiStack;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything the player "has" for recipe-tree purposes, keyed by SkyBlock id: the live
 * inventory and worn armor, plus {@link SkyItemTracker} (sacks, storage, wardrobe, equipment, pets,
 * hunting box, forge).
 * Cached for a second: EMI asks for the inventory very often.
 */
public final class SkyInventory {

    private static final long CACHE_MS = 1000;
    private static Map<String, Long> cached = Map.of();
    private static long cachedAt;

    private SkyInventory() {
    }

    /** SkyBlock id → total amount. */
    public static synchronized Map<String, Long> amounts() {
        long now = System.currentTimeMillis();
        if (now - cachedAt < CACHE_MS) return cached;
        Map<String, Long> out = new HashMap<>();
        // Own tracker (sacks, storage, hunting box, forge) + live inventory; SkyOcean not needed.
        out.putAll(SkyItemTracker.amounts());
        for (ItemStack stack : playerStacks()) {
            if (stack == null || stack.isEmpty()) continue;
            String id = SkyIds.of(stack);
            if (id != null) out.merge(id, (long) stack.getCount(), Long::sum);
        }
        cached = out;
        cachedAt = now;
        return out;
    }

    private static Map<String, Long> stacksFor;
    private static List<EmiStack> stacksCache = List.of();

    /** Stacks for EMI, one per SkyBlock id, using the index stack (SkyBlock-id comparison). */
    public static synchronized List<EmiStack> emiStacks(Map<String, EmiStack> indexById) {
        Map<String, Long> now = amounts();
        if (now == stacksFor) return stacksCache;
        List<EmiStack> out = new ArrayList<>(now.size());
        for (var e : now.entrySet()) {
            EmiStack base = indexById.get(e.getKey());
            if (base != null) out.add(base.copy().setAmount(e.getValue()));
        }
        stacksFor = now;
        stacksCache = List.copyOf(out);
        return stacksCache;
    }

    private static List<ItemStack> playerStacks() {
        var player = Minecraft.getInstance().player;
        if (player == null) return List.of();
        List<ItemStack> out = new ArrayList<>(player.getInventory().getNonEquipmentItems());
        // Worn armor counts too (the wardrobe skips its equipped set to avoid counting it twice).
        for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.FEET}) {
            out.add(player.getItemBySlot(slot));
        }
        return out;
    }
}
