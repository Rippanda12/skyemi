package dev.rippanda12.skyemi.emi;

import dev.emi.emi.api.stack.ItemEmiStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Index stack for a SkyBlock item. EMI's search index asks every stack for its tooltip
 * text, which for a plain ItemEmiStack runs every mod's tooltip callback (SkyHanni throws
 * and logs a stack trace for many of our items). Name + lore is all search needs, and it
 * is already on the stack, so return that directly. Hover tooltips are unaffected.
 */
public class SkyItemEmiStack extends ItemEmiStack {

    /** Lazily built data shared by every copy of this stack (copies never build their own). */
    private static final class Shared {
        volatile List<Component> searchText;
        volatile ItemStack renderStack;
        volatile Boolean cacheable;
        volatile Component name;
    }

    private final Shared shared;

    public SkyItemEmiStack(ItemStack stack) {
        super(stack);
        this.shared = new Shared();
    }

    private SkyItemEmiStack(net.minecraft.world.item.Item item, net.minecraft.core.component.DataComponentPatch patch,
                            long amount, Shared shared) {
        super(item, patch, amount);
        this.shared = shared;
    }

    /**
     * Keep the fast SkyBlock stack type through EMI's copies (inventory, recipe tree, recipe
     * bake). Built from item + component patch: no ItemStack is created, so other mods'
     * ItemStack-constructor hooks (SkyblockAPI's data types) don't run per copy.
     */
    @Override
    public SkyItemEmiStack copy() {
        SkyItemEmiStack c = new SkyItemEmiStack((net.minecraft.world.item.Item) getKey(), getComponentChanges(), getAmount(), shared);
        c.setChance(getChance());
        c.setRemainder(getRemainder());
        c.comparison = comparison;
        return c;
    }

    /** Shared, never-mutated stack used for drawing. */
    public ItemStack renderStack() {
        ItemStack stack = shared.renderStack;
        if (stack == null) shared.renderStack = stack = getItemStack();
        return stack;
    }

    @Override
    public Component getName() {
        Component n = shared.name;
        if (n == null) {
            // Our stacks always carry CUSTOM_NAME: read it from the component patch, no ItemStack.
            n = get(DataComponents.CUSTOM_NAME);
            if (n == null) n = renderStack().getHoverName();
            shared.name = n;
        }
        return n;
    }

    /** Cheap identity string (EMI's index bake stringifies every stack's whole component patch). */
    @Override
    public String toString() {
        return "skyblock:" + SkyEmiPlugin.skyblockId(this) + " x" + getAmount();
    }

    /**
     * Whether the icon can live in the sidebar texture cache: no enchant glint and no
     * animated textures (those must draw live every frame). Resolved once per stack.
     */
    public boolean isCacheable() {
        Boolean c = shared.cacheable;
        if (c == null) {
            ItemStack stack = renderStack();
            boolean ok = !stack.hasFoil();
            if (ok) {
                var mc = net.minecraft.client.Minecraft.getInstance();
                var rs = new net.minecraft.client.renderer.item.TrackingItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(rs, stack,
                        net.minecraft.world.item.ItemDisplayContext.GUI, mc.level, mc.player, 0);
                ok = !rs.isAnimated();
            }
            shared.cacheable = c = ok;
        }
        return c;
    }

    @Override
    public void render(GuiGraphicsExtractor draw, int x, int y, float delta, int flags) {
        // Never call super: ItemEmiStack.render() builds a fresh ItemStack before checking
        // flags, which runs every mod's ItemStack-constructor hook per slot per frame.
        if ((flags & RENDER_ICON) != 0) {
            draw.fakeItem(renderStack(), x, y);
        }
        if ((flags & RENDER_AMOUNT) != 0 && getAmount() != 1) {
            dev.emi.emi.EmiRenderHelper.renderAmount(dev.emi.emi.runtime.EmiDrawContext.wrap(draw), x, y,
                    Component.literal(String.valueOf(getAmount())));
        }
    }

    @Override
    public List<Component> getTooltipText() {
        List<Component> cached = shared.searchText;
        if (cached != null) return cached;
        List<Component> out = new ArrayList<>();
        out.add(getName());
        ItemLore lore = get(DataComponents.LORE);
        if (lore != null) out.addAll(lore.lines());
        return shared.searchText = List.copyOf(out);
    }
}
