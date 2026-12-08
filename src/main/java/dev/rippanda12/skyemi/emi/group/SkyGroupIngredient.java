package dev.rippanda12.skyemi.emi.group;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** One item-list slot standing for a whole family. Recipe lookups (R/U) cover every member. */
public final class SkyGroupIngredient implements EmiIngredient {

    private final String id;
    private final String name;
    private final List<EmiStack> members;

    SkyGroupIngredient(String id, String name, List<EmiStack> members) {
        this.id = id;
        this.name = name;
        this.members = List.copyOf(members);
    }

    public String id() {
        return id;
    }

    @Override
    public List<EmiStack> getEmiStacks() {
        return members;
    }

    @Override
    public EmiIngredient copy() {
        return this;
    }

    @Override
    public long getAmount() {
        return 1;
    }

    @Override
    public EmiIngredient setAmount(long amount) {
        return this;
    }

    @Override
    public float getChance() {
        return 1;
    }

    @Override
    public EmiIngredient setChance(float chance) {
        return this;
    }

    @Override
    public void render(GuiGraphicsExtractor draw, int x, int y, float delta, int flags) {
        renderBackground(draw, x, y);
        members.getFirst().render(draw, x, y, delta, flags & ~RENDER_AMOUNT);
        renderBadge(draw, x, y);
    }

    /** Slot tint behind the icon (drawn live even when the icon is cached). */
    public void renderBackground(GuiGraphicsExtractor draw, int x, int y) {
        draw.fill(x - 1, y - 1, x + 17, y + 17, SkyGroups.isExpanded(this) ? 0x4066AAFF : 0x40FFFFFF);
    }

    /** "+"/"-" marker over the icon. */
    public void renderBadge(GuiGraphicsExtractor draw, int x, int y) {
        draw.text(Minecraft.getInstance().font, SkyGroups.isExpanded(this) ? "-" : "+", x + 11, y - 1, 0xFFFFFF55, true);
    }

    @Override
    public List<ClientTooltipComponent> getTooltip() {
        List<ClientTooltipComponent> out = new ArrayList<>();
        out.add(line(Component.literal(name).withStyle(ChatFormatting.WHITE)));
        out.add(line(Component.literal(members.size() + " items").withStyle(ChatFormatting.GRAY)));
        out.add(line(Component.literal(SkyGroups.isExpanded(this) ? "Click to collapse" : "Click to expand")
                .withStyle(ChatFormatting.YELLOW)));
        return out;
    }

    private static ClientTooltipComponent line(Component c) {
        return ClientTooltipComponent.create(c.getVisualOrderText());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SkyGroupIngredient g && g.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
