package dev.rippanda12.skyemi.mixin;

import dev.rippanda12.skyemi.data.SkyMath;
import dev.emi.emi.screen.widget.EmiSearchWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/** Math in EMI search: "64*9+3" shows "= 579" above the search bar. */
@Mixin(value = EmiSearchWidget.class, remap = false)
public abstract class EmiSearchMathMixin {
    @Unique
    private static final Pattern MATHY = Pattern.compile("^[0-9.,\\s+\\-*/^%()xkmbtsehKMBTSEH]*[0-9][0-9.,\\s+\\-*/^%()xkmbtsehKMBTSEH]*$");
    @Unique
    private static final Pattern OPERATOR = Pattern.compile("[+\\-*/^%()x]");
    @Unique
    private String skyemi$lastInput = "";
    @Unique
    private String skyemi$lastResult;

    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void skyemi$drawResult(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        EditBox box = (EditBox) (Object) this;
        String text = box.getValue().trim();
        if (!text.equals(skyemi$lastInput)) {
            skyemi$lastInput = text;
            skyemi$lastResult = skyemi$eval(text);
        }
        if (skyemi$lastResult == null) return;
        var font = Minecraft.getInstance().font;
        String line = "= " + skyemi$lastResult;
        g.nextStratum();
        g.fill(box.getX() + box.getWidth() - font.width(line) - 4, box.getY() - 12, box.getX() + box.getWidth(), box.getY() - 1, 0xC0000000);
        g.text(font, line, box.getX() + box.getWidth() - font.width(line) - 2, box.getY() - 10, 0xFF55FF55, true);
    }

    @Unique
    private static String skyemi$eval(String text) {
        if (text.isEmpty() || !MATHY.matcher(text).matches() || !OPERATOR.matcher(text).find()) return null;
        try {
            BigDecimal v = SkyMath.eval(text);
            BigDecimal r = v.setScale(4, RoundingMode.HALF_UP).stripTrailingZeros();
            if (r.scale() < 0) r = r.setScale(0);
            return r.scale() == 0 ? String.format(java.util.Locale.ROOT, "%,d", r.toBigInteger()) : r.toPlainString();
        } catch (Exception | StackOverflowError e) {
            return null;
        }
    }
}
