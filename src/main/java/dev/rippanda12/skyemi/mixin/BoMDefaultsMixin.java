package dev.rippanda12.skyemi.mixin;

import dev.rippanda12.skyemi.SkyEmi;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.bom.BoM;
import dev.rippanda12.skyemi.emi.SkyEmiPlugin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Default recipes for the recipe tree. "Uncraft" recipes (item from its own compressed form,
 * e.g. DIAMOND_BLOCK -> DIAMOND, ENCHANTED_DIAMOND_BLOCK -> ENCHANTED_DIAMOND) are never
 * defaults: following them sends the tree back up the compression chain. Of what remains, an
 * item with exactly one recipe gets it as default. User-chosen defaults (BoM.addedRecipes) win.
 */
@Mixin(value = BoM.class, remap = false)
public class BoMDefaultsMixin {

    @Inject(method = "reload", at = @At("RETURN"), require = 1)
    private static void skyemi$defaultSingleRecipes(CallbackInfo ci) {
        // output id -> recipes producing it; recipe -> its input ids
        Map<String, List<EmiRecipe>> byOutput = new HashMap<>();
        Map<String, EmiStack> outputStack = new HashMap<>();
        Map<EmiRecipe, Set<String>> inputIds = new HashMap<>();
        for (EmiRecipe recipe : EmiApi.getRecipeManager().getRecipes()) {
            if (tier(recipe) == 0) continue;
            Set<String> ins = new HashSet<>();
            for (EmiIngredient in : recipe.getInputs()) {
                for (EmiStack s : in.getEmiStacks()) {
                    String id = SkyEmiPlugin.treeKey(s);
                    if (id != null) ins.add(id);
                }
            }
            inputIds.put(recipe, ins);
            for (EmiStack out : recipe.getOutputs()) {
                String id = SkyEmiPlugin.treeKey(out);
                if (id == null) continue;
                byOutput.computeIfAbsent(id, k -> new ArrayList<>()).add(recipe);
                outputStack.putIfAbsent(id, out);
            }
        }
        int added = 0, uncrafts = 0;
        for (var e : byOutput.entrySet()) {
            String outId = e.getKey();
            List<EmiRecipe> candidates = new ArrayList<>();
            for (EmiRecipe r : e.getValue()) {
                if (isUncraft(outId, r, byOutput, inputIds)) {
                    uncrafts++;
                } else {
                    candidates.add(r);
                }
            }
            // Crafting-type recipes win; shops/trades/upgrades only when there is no crafting-type one.
            List<EmiRecipe> primary = candidates.stream().filter(r -> tier(r) == 1).toList();
            if (!primary.isEmpty()) candidates = primary;
            if (candidates.size() != 1) continue;
            if (BoM.defaultRecipes.putIfAbsent(outputStack.get(outId), candidates.getFirst()) == null) added++;
        }
        SkyEmi.LOGGER.info(
                "Recipe tree defaults: {} items defaulted, {} uncraft recipes skipped", added, uncrafts);
    }

    /** 1 = crafting-type, 2 = acquisition (shop, trade, upgrade), 0 = not a tree recipe. */
    private static int tier(EmiRecipe r) {
        var c = r.getCategory();
        if (SkyEmiPlugin.isSkyBlockCategory(c)) return 1;
        // Other mods' recipes: SkyGarden mutations are crafting-type; Shardsmith marks fusions that beat
        // hunting with ids under "shardsmith:fusion/faster/".
        String ns = c == null ? "" : c.getId().getNamespace();
        if (ns.equals("skygarden")) return 1;
        if (ns.equals("shardsmith")) return r.getId() != null && r.getId().getPath().startsWith("fusion/faster/") ? 1 : 0;
        if (c == SkyEmiPlugin.TRADE && r instanceof dev.rippanda12.skyemi.emi.SkyTradeRecipe t && t.stranded()) return 0;
        if (c == SkyEmiPlugin.NPC_SHOP || c == SkyEmiPlugin.TRADE || c == SkyEmiPlugin.KAT
                || c == SkyEmiPlugin.ESSENCE) return 2;
        return 0;
    }

    /** True if some input of {@code r} is itself crafted from {@code outId} (r reverses a compression). */
    private static boolean isUncraft(String outId, EmiRecipe r, Map<String, List<EmiRecipe>> byOutput,
                                     Map<EmiRecipe, Set<String>> inputIds) {
        for (String in : inputIds.getOrDefault(r, Set.of())) {
            for (EmiRecipe inRecipe : byOutput.getOrDefault(in, List.of())) {
                if (inputIds.getOrDefault(inRecipe, Set.of()).contains(outId)) return true;
            }
        }
        return false;
    }
}
