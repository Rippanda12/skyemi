package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyStackFactory;
import dev.rippanda12.skyemi.data.SkyIds;
import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyRecipeDef;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;

/** Kat pet upgrade: pet + items + coins over time → next-rarity pet. */
public class SkyKatRecipe extends BasicEmiRecipe {

    private final EmiStack pet;
    private final int coins, time;
    private final String inId, outId;
    private final SkyItemIndex registry;

    private SkyKatRecipe(SkyItem item, int index, EmiStack pet, java.util.List<EmiStack> items, EmiStack out, int coins, int time, String inId, String outId, SkyItemIndex registry) {
        super(SkyEmiPlugin.KAT, SkyText.recipeId("katgrade/", item.id() + "_" + index), 140, 54);
        this.pet = pet;
        this.coins = coins;
        this.time = time;
        this.inId = inId;
        this.outId = outId;
        this.registry = registry;
        inputs.add(pet);
        inputs.addAll(items);
        outputs.add(out);
    }

    static SkyKatRecipe create(SkyItem item, int index, SkyRecipeDef.KatGrade recipe, SkyItemIndex registry) {
        EmiStack pet = SkyStacks.byId(recipe.input(), 1, registry);
        EmiStack out = SkyStacks.byId(recipe.output(), 1, registry);
        if (pet.isEmpty() || out.isEmpty()) return null;
        java.util.List<EmiStack> items = new java.util.ArrayList<>();
        for (String raw : recipe.items()) {
            EmiStack s = SkyStacks.ref(raw, registry);
            if (!s.isEmpty()) items.add(s);
        }
        return new SkyKatRecipe(item, index, pet, items, out, (int) recipe.coins(), recipe.time(), recipe.input(), recipe.output(), registry);
    }

    /** Pet XP picked in the recipe view, or from a pet (U/R on it); -1 = as listed. Shared by all Kat recipes. */
    private static long xp = -1;

    /** Called when U/R is pressed on a real pet: its total XP carries over to the next rarity. */
    public static void setPetXp(long totalXp) {
        xp = totalXp;
    }

    private static final java.util.regex.Pattern LV100 = java.util.regex.Pattern.compile("(?<!\\d)100(?!\\d)");

    private static int tier(String id) {
        int t = SkyIds.levelSuffix(id);
        return t < 0 ? 0 : t;
    }

    private int inLevel() {
        return xp < 0 ? 0 : SkyPetXp.levelFor(tier(inId), xp);
    }

    /** Kat keeps the pet's XP; the same XP is a lower level at the higher rarity. */
    private int outputLevel() {
        return xp < 0 ? 0 : SkyPetXp.levelFor(tier(outId), xp);
    }

    private void setLevel(int lv) {
        xp = lv <= 0 ? -1 : SkyPetXp.xpFor(tier(inId), lv);
    }

    /** Kat gives 0.3% off the coin cost per pet level; time is fixed. */
    private long scaledCoins() {
        return Math.round(coins * (1.0 - 0.003 * inLevel()));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.add(new PetSlot(pet, inId, 0, 0, this::inLevel));
        for (int i = 1; i < Math.min(inputs.size(), 5); i++) {
            widgets.addSlot(inputs.get(i), i * 18, 0);
        }
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 92, 1);
        widgets.add(new PetSlot((EmiStack) outputs.getFirst(), outId, 120, 0, this::outputLevel)).recipeContext(this);
        widgets.add(new Slider());
    }

    /** Pet slot that shows the pet at the picked level (name and lore rewritten from Lv 100). */
    private final class PetSlot extends dev.emi.emi.api.widget.SlotWidget {
        private final String id;
        private final java.util.function.IntSupplier lv;
        private int builtLv = -1;
        private EmiStack built;

        PetSlot(EmiStack base, String id, int x, int y, java.util.function.IntSupplier lv) {
            super(base, x, y);
            this.id = id;
            this.lv = lv;
        }

        @Override
        public dev.emi.emi.api.stack.EmiIngredient getStack() {
            int l = lv.getAsInt();
            if (l <= 0) return stack;
            if (l != builtLv) {
                builtLv = l;
                built = leveled(l);
            }
            return built == null ? stack : built;
        }

        private EmiStack leveled(int l) {
            SkyItem neu = registry.find(id).orElse(null);
            if (neu == null) return null;
            var item = SkyStackFactory.build(neu).copy();
            String rep = String.valueOf(l);
            if (neu.displayName() != null && !neu.displayName().isEmpty()) {
                item.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                        SkyText.parse(LV100.matcher(neu.displayName()).replaceFirst(rep)));
            }
            if (neu.lore() != null && !neu.lore().isEmpty()) {
                java.util.List<Component> lore = new java.util.ArrayList<>();
                for (String line : neu.lore()) {
                    lore.add(SkyText.parse(LV100.matcher(line).replaceFirst(rep)));
                }
                item.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
            }
            EmiStack s = EmiStack.of(item);
            return s;
        }
    }

    /** SkyHanni (MoulConfig) style slider: dark track, green knob, value box. Click or drag. */
    private final class Slider extends dev.emi.emi.api.widget.Widget {
        private static final int X = 0, Y = 22, W = 140, H = 16, BOX_W = 26;
        private static final int BORDER = 0xFF151517, SHADOW = 0xFF09090B, ON = 0xFF353535, OFF = 0xFF282828,
                KNOB_RING = 0xFF33984B, KNOB = 0xFF5AC54F;
        private boolean dragging;

        private int trackW() {
            return W - BOX_W - 4;
        }

        @Override
        public dev.emi.emi.api.widget.Bounds getBounds() {
            return new dev.emi.emi.api.widget.Bounds(X, Y, W, H);
        }

        private void setFromMouse(int mx) {
            double t = (mx - X - 4) / (double) (trackW() - 8);
            setLevel(Math.clamp((int) Math.round(t * 100), 0, 100));
        }

        @Override
        public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float delta) {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (dragging) {
                if (org.lwjgl.glfw.GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) == org.lwjgl.glfw.GLFW.GLFW_PRESS) setFromMouse(mx);
                else dragging = false;
            }
            int lv = inLevel();
            int x = X, y = Y, w = trackW();
            int knobX = x + 4 + (int) Math.round(lv / 100.0 * (w - 8)) - 4;
            g.fill(x, y + 4, x + w, y + 5, BORDER);
            g.fill(x, y + 10, x + w, y + 11, BORDER);
            g.fill(x, y + 11, x + w, y + 12, SHADOW);
            g.fill(x, y + 5, x + 1, y + 10, BORDER);
            g.fill(x + w - 1, y + 5, x + w, y + 10, BORDER);
            g.fill(x + 1, y + 5, knobX + 4, y + 10, ON);
            g.fill(knobX + 4, y + 5, x + w - 1, y + 10, OFF);
            boolean hover = getBounds().contains(mx, my) || dragging;
            g.fill(knobX + 1, y, knobX + 7, y + 15, BORDER);
            g.fill(knobX + 1, y + 15, knobX + 7, y + 16, SHADOW);
            g.fill(knobX + 2, y + 1, knobX + 6, y + 14, KNOB_RING);
            g.fill(knobX + 3, y + 2, knobX + 5, y + 13, hover ? 0xFF7FE070 : KNOB);
            int bx = x + W - BOX_W;
            g.fill(bx, y + 1, bx + BOX_W, y + 15, BORDER);
            g.fill(bx + 1, y + 2, bx + BOX_W - 1, y + 14, OFF);
            var font = mc.font;
            String v = lv == 0 ? "-" : String.valueOf(lv);
            g.text(font, v, bx + (BOX_W - font.width(v)) / 2, y + 4, 0xFFFFFFFF, false);
            StringBuilder sb = new StringBuilder();
            if (lv > 0) sb.append("Lv ").append(lv).append(" → ").append(outputLevel()).append("  ·  ");
            if (coins > 0) sb.append(String.format("%,d", scaledCoins())).append(" coins");
            if (time > 0) sb.append("  ·  ").append(SkyStacks.formatTime(time));
            g.text(font, sb.toString(), 0, 42, SkyUi.textColor(), false);
        }

        @Override
        public boolean mouseClicked(int mx, int my, int button) {
            if (button != 0) return false;
            if (mx < X + trackW()) {
                setFromMouse(mx);
                dragging = true;
            }
            return true;
        }

        @Override
        public java.util.List<net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent> getTooltip(int mx, int my) {
            java.util.List<String> lines = new java.util.ArrayList<>();
            if (xp < 0) lines.add("Pick a pet level, or press U on your pet");
            else {
                lines.add(String.format("%,d pet XP", xp));
                long max = SkyPetXp.xpFor(tier(inId), 100);
                if (xp > max) lines.add(String.format("%,d XP over level 100", xp - max));
                lines.add("Coins -" + String.format("%.1f", 0.3 * inLevel()) + "%, becomes Lv " + outputLevel());
            }
            return lines.stream().map(l -> net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent.create(
                    Component.literal(l).getVisualOrderText())).toList();
        }
    }
}
