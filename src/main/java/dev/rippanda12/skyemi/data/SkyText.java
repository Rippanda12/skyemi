package dev.rippanda12.skyemi.data;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.Locale;

/** Legacy § text helpers and recipe identifiers. */
public final class SkyText {
    /** Namespace of recipe ids. Changing it resets EMI favorites and recipe-tree choices. */
    public static final String RECIPE_NAMESPACE = "skyemi";

    private SkyText() {}

    /** Removes § formatting codes. Null becomes "". */
    public static String strip(String text) {
        if (text == null || text.isEmpty()) return "";
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) { i++; continue; }
            out.append(c);
        }
        return out.toString();
    }

    /** Turns § text into a Component. A colour code resets the other styles, as in vanilla. */
    public static Component parse(String text) {
        MutableComponent root = Component.empty();
        if (text == null || text.isEmpty()) return root;
        Style style = Style.EMPTY.withItalic(false);
        StringBuilder run = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(++i));
                ChatFormatting f = ChatFormatting.getByCode(code);
                if (f == null) continue;
                if (!run.isEmpty()) { root.append(Component.literal(run.toString()).setStyle(style)); run.setLength(0); }
                if (f == ChatFormatting.RESET) style = Style.EMPTY.withItalic(false);
                else if ((code >= '0' && code <= '9') || (code >= 'a' && code <= 'f')) style = Style.EMPTY.withItalic(false).withColor(f);
                else style = style.applyFormat(f);
                continue;
            }
            run.append(c);
        }
        if (!run.isEmpty()) root.append(Component.literal(run.toString()).setStyle(style));
        return root;
    }

    /** {@code <namespace>:<prefix><name>}, with the name lowercased and invalid path chars replaced by '_'. */
    public static Identifier recipeId(String prefix, String name) {
        String s = name.toLowerCase(Locale.ROOT);
        StringBuilder path = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            path.append(Identifier.isAllowedInIdentifier(c) ? c : '_');
        }
        return Identifier.fromNamespaceAndPath(RECIPE_NAMESPACE, prefix + path);
    }
}
