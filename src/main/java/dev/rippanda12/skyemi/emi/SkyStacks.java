package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyRecipeDef;
import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.rippanda12.skyemi.data.SkyStackFactory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Building EMI stacks from NEU data for every category. */
public final class SkyStacks {

    private SkyStacks() {
    }

    /** One built stack per item per load; recipe stacks are cheap copies of it. */
    private static final java.util.Map<SkyItem, Object> PROTOTYPES = new java.util.concurrent.ConcurrentHashMap<>();

    /** Forget built stacks (start of each EMI load). */
    public static void resetPrototypes() {
        PROTOTYPES.clear();
        SkyStackFactory.clearCache();
    }

    /** The shared index stack for an item (built once per load); EMPTY if it can't be built. */
    public static EmiStack prototype(SkyItem item) {
        Object proto = PROTOTYPES.computeIfAbsent(item, i -> {
            ItemStack st = SkyStackFactory.build(i);
            return st.isEmpty() ? NONE : new SkyItemEmiStack(st);
        });
        return proto instanceof SkyItemEmiStack s ? s : EmiStack.EMPTY;
    }

    private static final Object NONE = new Object();

    public static EmiStack of(@Nullable SkyItem item, long amount) {
        if (item == null) return EmiStack.EMPTY;
        EmiStack proto = prototype(item);
        return proto.isEmpty() ? EmiStack.EMPTY : proto.copy().setAmount(amount);
    }

    public static EmiStack of(@Nullable SkyItem item) {
        return of(item, 1);
    }

    /** "ITEM_ID:COUNT" (or "ITEM_ID") → stack; EMPTY when unknown. */
    public static EmiStack ref(@Nullable String raw, SkyItemIndex registry) {
        if (raw == null || raw.isBlank()) return EmiStack.EMPTY;
        SkyRecipeDef.Ref ref = SkyRecipeDef.Ref.parse(raw);
        return ref == null ? EmiStack.EMPTY : of(registry.get(ref.id()), ref.count());
    }

    public static EmiStack byId(@Nullable String id, long amount, SkyItemIndex registry) {
        if (id == null) return EmiStack.EMPTY;
        return of(registry.get(id), amount);
    }

    /** Display-only coin cost (not a SkyBlock item, never indexed). */
    public static EmiStack coins(long amount) {
        ItemStack gold = new ItemStack(Items.GOLD_NUGGET);
        gold.set(DataComponents.CUSTOM_NAME, Component.literal("§6" + String.format("%,d", amount) + " Coins"));
        return EmiStack.of(gold).setAmount(amount);
    }

    public static boolean isCoins(dev.emi.emi.api.stack.EmiIngredient s) {
        return s instanceof EmiStack e && !(e instanceof SkyItemEmiStack) && e.getKey() == Items.GOLD_NUGGET;
    }

    /** Moves coin costs to the end, keeping the rest in order. */
    public static <T extends dev.emi.emi.api.stack.EmiIngredient> void coinsLast(List<T> list) {
        List<T> coins = new java.util.ArrayList<>();
        list.removeIf(s -> isCoins(s) && coins.add(s));
        list.addAll(coins);
    }

    /** Value after "Label:" in an item's lore, colors stripped; "" if absent. */
    public static String loreValue(@Nullable List<String> lore, String label) {
        if (lore == null) return "";
        for (String raw : lore) {
            String line = SkyText.strip(raw);
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).trim().toLowerCase().endsWith(label.toLowerCase())
                    && colon + 1 < line.length()) {
                return line.substring(colon + 1).trim();
            }
        }
        return "";
    }

    public static String formatTime(int seconds) {
        return SkyForgeRecipe.formatDuration(seconds);
    }
}
