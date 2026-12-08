package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyConstants;
import dev.rippanda12.skyemi.SkyEmi;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyRecipeDef;
import dev.rippanda12.skyemi.data.SkyItemIndex;
import dev.rippanda12.skyemi.data.SkyStackFactory;
import dev.rippanda12.skyemi.data.SkyIds;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.runtime.EmiReloadManager;
import dev.rippanda12.skyemi.emi.group.SkyGroups;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Registers SkyBlock items and recipes with EMI. NEU data loads asynchronously, so the
 * first EMI load usually finds no data; once data is ready we ask EMI to reload.
 */
@EmiEntrypoint
public class SkyEmiPlugin implements EmiPlugin {

    public static final EmiRecipeCategory CRAFTING = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "crafting"),
            EmiStack.of(Items.CRAFTING_TABLE));

    public static final EmiRecipeCategory FORGE = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "forge"),
            EmiStack.of(Items.ANVIL));
    public static final EmiRecipeCategory DROPS = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "drops"),
            EmiStack.of(Items.IRON_SWORD));
    public static final EmiRecipeCategory NPC_SHOP = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "npc_shop"),
            EmiStack.of(Items.EMERALD));
    public static final EmiRecipeCategory TRADE = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "trade"),
            EmiStack.of(Items.GOLD_INGOT));
    public static final EmiRecipeCategory KAT = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "kat"),
            EmiStack.of(Items.BONE));
    public static final EmiRecipeCategory ESSENCE = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "essence"),
            EmiStack.of(Items.NETHER_STAR));
    public static final EmiRecipeCategory REFORGE = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "reforge"),
            EmiStack.of(Items.ANVIL));
    public static final EmiRecipeCategory REFORGE_STONE = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "reforge_stone"),
            EmiStack.of(Items.ANVIL));
    public static final EmiRecipeCategory POWER = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "power"),
            EmiStack.of(Items.REDSTONE));
    public static final EmiRecipeCategory VISITOR = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "visitor"),
            EmiStack.of(Items.VILLAGER_SPAWN_EGG));
    public static final EmiRecipeCategory WIKI = new EmiRecipeCategory(
            Identifier.fromNamespaceAndPath(SkyEmi.MOD_ID, "wiki"),
            EmiStack.of(Items.BOOK));

    /** Two stacks are the same SkyBlock item iff their SkyBlock ids match (null = vanilla). */
    private static final Comparison SKYBLOCK_ID = Comparison.of(
            (a, b) -> Objects.equals(skyblockId(a), skyblockId(b)) && star(a) == star(b),
            s -> Objects.hashCode(skyblockId(s)));



    /** Recipe namespaces kept: ours, plus SkyGarden's mutations and Shardsmith's fusions. */
    private static final java.util.Set<String> OWN_NAMESPACES = java.util.Set.of(SkyEmi.MOD_ID, "skygarden", "shardsmith");

    @Override
    public void register(EmiRegistry registry) {

        SkyItemIndex items = dev.rippanda12.skyemi.data.SkyData.items();
        if (items == null || !SkyEmi.isDataReady()) {
            SkyEmi.LOGGER.info("EMI loaded before SkyBlock data; will reload once data is ready.");
            return;
        }

        // SkyBlock only: drop every non-SkyBlock recipe and every stack without a SkyBlock id.
        registry.removeRecipes(r -> r.getCategory() == null
                || !OWN_NAMESPACES.contains(r.getCategory().getId().getNamespace()));
        registry.removeEmiStacks(s -> skyblockId(s) == null);

        registry.addCategory(CRAFTING);
        registry.addWorkstation(CRAFTING, EmiStack.of(Items.CRAFTING_TABLE));
        registry.addCategory(FORGE);
        registry.addCategory(DROPS);
        registry.addCategory(NPC_SHOP);
        registry.addCategory(TRADE);
        registry.addCategory(KAT);
        registry.addCategory(ESSENCE);
        registry.addCategory(REFORGE);
        registry.addCategory(REFORGE_STONE);
        registry.addWorkstation(REFORGE_STONE, EmiStack.of(Items.ANVIL));
        registry.addCategory(POWER);
        registry.addCategory(VISITOR);
        registry.addCategory(WIKI);

        // EMI's "+" button runs /viewrecipe, from the inventory (null key) and Hypixel chest menus.
        registry.addRecipeHandler(null, new ViewRecipeHandler<>());
        for (var type : java.util.List.of(net.minecraft.world.inventory.MenuType.GENERIC_9x1,
                net.minecraft.world.inventory.MenuType.GENERIC_9x2, net.minecraft.world.inventory.MenuType.GENERIC_9x3,
                net.minecraft.world.inventory.MenuType.GENERIC_9x4, net.minecraft.world.inventory.MenuType.GENERIC_9x5,
                net.minecraft.world.inventory.MenuType.GENERIC_9x6)) {
            registry.addRecipeHandler(type, new ViewRecipeHandler<>());
        }

        for (var item : BuiltInRegistries.ITEM) {
            registry.setDefaultComparison(item, SKYBLOCK_ID);
        }

        int stacks = 0, crafting = 0, forge = 0, extra = 0, untagged = 0;
        java.util.Map<String, EmiStack> byId = new java.util.HashMap<>();
        // NEU "trade" entries: drop any item an NPC shop already sells.
        java.util.Set<String> shopSold = new java.util.HashSet<>();
        for (SkyItem item : items.listed()) {
            for (SkyRecipeDef r : recipesOf(item)) {
                if (r instanceof SkyRecipeDef.NpcShop n && n.result() != null) shopSold.add(SkyRecipeDef.Ref.parse(n.result()).id());
            }
        }
        SkyStacks.resetPrototypes();
        try {
            // Build every item's stack up front on all cores (each is independent).
            long t0 = System.currentTimeMillis();
            try {
                items.listed().parallelStream().forEach(SkyStacks::prototype);
            } catch (RuntimeException e) {
                SkyEmi.LOGGER.warn("Parallel stack build failed; building on this thread", e);
            }
            SkyEmi.LOGGER.info("Built item stacks in {}ms", System.currentTimeMillis() - t0);
            for (SkyItem item : items.listed()) {
                EmiStack emiStack = SkyStacks.prototype(item);
                if (emiStack.isEmpty()) continue;
                if (skyblockId(emiStack) == null) {
                    untagged++;
                    continue;
                }
                registry.addEmiStack(emiStack);
                byId.putIfAbsent(item.id(), emiStack);
                stacks++;

                var wiki = SkyWikiInfoRecipe.create(item, emiStack);
                if (wiki != null) {
                    registry.addRecipe(wiki);
                    extra++;
                }
                int index = 0;
                for (SkyRecipeDef recipe : recipesOf(item)) {
                    index++;
                    dev.emi.emi.api.recipe.EmiRecipe other = switch (recipe) {
                        case SkyRecipeDef.Drops d -> SkyDropsRecipe.create(item, d, items);
                        case SkyRecipeDef.NpcShop n -> SkyNpcShopRecipe.create(item, index, n, items);
                        case SkyRecipeDef.Trade t -> t.cost() == null || shopSold.contains(t.result() != null ? SkyRecipeDef.Ref.parse(t.result()).id() : item.id())
                                ? null : SkyTradeRecipe.create(item, index, t, items);
                        case SkyRecipeDef.KatGrade k -> SkyKatRecipe.create(item, index, k, items);
                        default -> null;
                    };
                    if (other != null) {
                        registry.addRecipe(other);
                        extra++;
                        continue;
                    }
                    if (recipe instanceof SkyRecipeDef.Forge f) {
                        var emi = SkyForgeRecipe.create(item, f, items);
                        if (emi != null) {
                            registry.addRecipe(emi);
                            forge++;
                        }
                    } else if (recipe instanceof SkyRecipeDef.Crafting c) {
                        var emi = SkyCraftingRecipe.create(item, c, items);
                        if (emi != null) {
                            registry.addRecipe(emi);
                            crafting++;
                        }
                    }
                }
            }
        } finally {
        }
        var generated = new java.util.ArrayList<dev.emi.emi.api.recipe.EmiRecipe>();
        for (var gen : java.util.List.<java.util.function.Supplier<java.util.List<dev.emi.emi.api.recipe.EmiRecipe>>>of(
                () -> SkyEssenceRecipe.generateAll(SkyConstants.get(), items),
                () -> SkyReforgeRecipe.generateAll(SkyConstants.get(), items, byId),
                () -> SkyPowerRecipe.generateAll(items),
                () -> SkyVisitorRecipe.generateAll(items))) {
            try {
                generated.addAll(gen.get());
            } catch (Exception e) {
                SkyEmi.LOGGER.error("Recipe generator failed", e);
            }
        }
        generated.forEach(registry::addRecipe);
        extra += generated.size();
        SkyGroups.rebuild(items, byId);
        SkyTags.rebuild();
        indexStacks = java.util.Map.copyOf(byId);
        SkyEmiState.markLoadedWithData();
        SkyEmi.LOGGER.info("Registered {} SkyBlock stacks, {} crafting, {} forge and {} other recipes with EMI ({} items had no SkyBlock id)",
                stacks, crafting, forge, extra, untagged);
    }

    static List<SkyRecipeDef> recipesOf(SkyItem item) {
        return dev.rippanda12.skyemi.data.RecipeParser.parse(item);
    }

    private static volatile java.util.Map<String, EmiStack> indexStacks = java.util.Map.of();

    /** SkyBlock id → index stack, from the last load. */
    public static java.util.Map<String, EmiStack> indexStacks() {
        return indexStacks;
    }

    public static boolean isSkyBlockCategory(EmiRecipeCategory category) {
        return category == CRAFTING || category == FORGE;
    }

    /**
     * SkyBlock id of an EMI stack, read from its CUSTOM_DATA component. Never builds an
     * ItemStack: this runs on every EMI hash/equality check (recipe bake, lookups, render).
     */
    public static final String STAR_KEY = "skyemi_star";

    /** Essence star level we tagged on a stack (0 for normal stacks). */
    public static int star(EmiStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data == null) return 0;
        var tag = dev.rippanda12.skyemi.data.SkyIdHolder.tagOf(data);
        return tag.getIntOr(STAR_KEY, 0);
    }

    /** SkyBlock id plus "#star" for starred stacks: one recipe-tree node per star level. */
    public static String treeKey(EmiStack stack) {
        String id = skyblockId(stack);
        if (id == null) return null;
        int st = star(stack);
        return st > 0 ? id + "#" + st : id;
    }

    public static String skyblockId(EmiStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return dev.rippanda12.skyemi.data.SkyIdHolder.idOf(stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA));
    }

}
