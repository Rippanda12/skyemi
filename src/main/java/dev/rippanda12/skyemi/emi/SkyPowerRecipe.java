package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Power stone (uses): 9 stones at the Thaumaturgist unlock the power. Shows its stats at your
 * Accessory Power (read from the Accessory Bag in /bags), scaled from the lore's reference power.
 */
public class SkyPowerRecipe extends BasicEmiRecipe {

    private static final Pattern AT_POWER = Pattern.compile("At ([\\d,]+) Accessory Power:");
    /** "+80.99<icon> Strength": sign, number, rest. */
    private static final Pattern STAT = Pattern.compile("^(§.)?([+-])([\\d.,]+)(.*)$");

    private final int basePower;
    private final List<String> scaled;
    private final List<String> fixed;

    private SkyPowerRecipe(SkyItem item, EmiStack stone, int basePower, List<String> scaled, List<String> fixed) {
        super(SkyEmiPlugin.POWER, SkyText.recipeId("power/", item.id()), 150, 30 + 10 * (scaled.size() + fixed.size()));
        this.basePower = basePower;
        this.scaled = scaled;
        this.fixed = fixed;
        inputs.add(stone);
    }

    static List<EmiRecipe> generateAll(SkyItemIndex items) {
        List<EmiRecipe> out = new ArrayList<>();
        for (SkyItem item : items.all()) {
            List<String> lore = item.lore();
            if (lore == null || lore.isEmpty() || !SkyText.strip(lore.getLast()).endsWith("POWER STONE")) continue;
            int base = 0, i = 0;
            for (; i < lore.size(); i++) {
                Matcher m = AT_POWER.matcher(SkyText.strip(lore.get(i)));
                if (m.find()) {
                    base = Integer.parseInt(m.group(1).replace(",", ""));
                    break;
                }
            }
            if (base == 0) continue;
            List<String> scaled = new ArrayList<>(), fixed = new ArrayList<>();
            for (i++; i < lore.size() && !lore.get(i).isBlank(); i++) scaled.add(lore.get(i));
            for (i++; i < lore.size() && !lore.get(i).isBlank(); i++) fixed.add(lore.get(i));
            EmiStack stone = SkyStacks.of(item, 9);
            if (scaled.isEmpty() || stone.isEmpty()) continue;
            out.add(new SkyPowerRecipe(item, stone, base, scaled, fixed));
        }
        return out;
    }

    /** Hypixel's power-stat curve: 29.97 * ln(0.0019 * MP + 1)^1.2. */
    private static double curve(int mp) {
        return 29.97 * Math.pow(Math.log(0.0019 * mp + 1), 1.2);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.getFirst(), 0, 0);
        widgets.add(new Widget() {
            @Override
            public Bounds getBounds() {
                return new Bounds(20, 0, getDisplayWidth() - 20, getDisplayHeight());
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
                var font = Minecraft.getInstance().font;
                int mp = SkyItemTracker.accessoryPower();
                int at = mp > 0 ? mp : basePower;
                double factor = curve(at) / curve(basePower);
                draw.text(font, "Thaumaturgist (x9)", 22, 1, SkyUi.textColor(), false);
                draw.text(font, mp > 0 ? "At your " + mp + " AP:" : "At " + basePower + " AP (open /bags for yours):",
                        22, 10, SkyUi.textColor(), false);
                int y = 24;
                for (String line : scaled) {
                    Matcher m = STAT.matcher(line);
                    String text = line;
                    if (m.matches()) {
                        double v = Double.parseDouble(m.group(3).replace(",", "")) * factor;
                        text = (m.group(1) == null ? "" : m.group(1)) + m.group(2) + String.format("%.2f", v) + m.group(4);
                    }
                    draw.text(font, SkyText.parse(text), 0, y, 0xFFFFFFFF, true);
                    y += 10;
                }
                for (String line : fixed) {
                    draw.text(font, SkyText.parse(line), 0, y, 0xFFFFFFFF, true);
                    y += 10;
                }
            }
        });
    }
}
