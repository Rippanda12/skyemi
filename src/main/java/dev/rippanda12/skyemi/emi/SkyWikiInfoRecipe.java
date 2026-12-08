package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyText;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Item info: requirements (crafttext / slayer) as wrapped text, plus Wiki and SkyHanni
 * navigation buttons. Raw URLs are not shown; the Wiki button opens the first one.
 */
public class SkyWikiInfoRecipe extends BasicEmiRecipe {

    private static final int WIDTH = 150;
    private static final int TEXT_X = 22;

    private final SkyItem item;
    private final SkyUi.Lazy lines;
    private final boolean hasButtons;

    private SkyWikiInfoRecipe(SkyItem item, EmiStack stack, SkyUi.Lazy lines, boolean hasButtons) {
        super(SkyEmiPlugin.WIKI, SkyText.recipeId("wiki/", item.id()), WIDTH, 18);
        this.item = item;
        this.lines = lines;
        this.hasButtons = hasButtons;
        outputs.add(stack);
    }

    static @Nullable SkyWikiInfoRecipe create(SkyItem item, EmiStack stack) {
        List<Component> text = new ArrayList<>();
        if (item.craftText() != null && !item.craftText().isBlank()) {
            text.add(Component.literal("Req: " + SkyText.strip(item.craftText())).withStyle(ChatFormatting.RED));
        }
        if (item.slayerReq() != null && !item.slayerReq().isBlank()) {
            text.add(Component.literal("Slayer: " + item.slayerReq()).withStyle(ChatFormatting.DARK_RED));
        }
        if (item.info() != null) {
            for (String line : item.info()) {
                if (line == null || line.isBlank() || line.trim().startsWith("http")) continue;
                text.add(Component.literal(SkyText.strip(line)).withStyle(ChatFormatting.GRAY));
            }
        }
        boolean buttons = SkyUi.wikiUrl(item) != null || SkyUi.canNavigate(item);
        if (text.isEmpty() && !buttons) return null;
        return new SkyWikiInfoRecipe(item, stack, new SkyUi.Lazy(text, WIDTH - TEXT_X), buttons);
    }

    @Override
    public int getDisplayHeight() {
        return Math.max(18, lines.size() * 10 + (hasButtons ? 17 : 0));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(outputs.getFirst(), 0, 0).recipeContext(this);
        int y = SkyUi.addWrapped(widgets, lines.get(), TEXT_X, 0);
        if (hasButtons) SkyUi.addInfoButtons(widgets, item, TEXT_X, lines.size() == 0 ? 3 : y + 2);
    }
}
