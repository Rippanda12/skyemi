package dev.rippanda12.skyemi.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** SkyBlock ids as the NEU repo names them, read from an item's custom data. */
public final class SkyIds {
    private static final String[] RARITIES = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};

    private SkyIds() {}

    /** Repo id of a stack (cached on its custom data). */
    public static @Nullable String of(@Nullable ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : SkyIdHolder.idOf(stack.get(DataComponents.CUSTOM_DATA));
    }

    public static @Nullable String viewRecipeId(@Nullable ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : viewRecipeId(SkyIdHolder.tagOf(stack.get(DataComponents.CUSTOM_DATA)));
    }

    /**
     * Repo id for an item's custom data. Live Hypixel items keep it at the root; repo items under
     * ExtraAttributes. Pets, single-enchant books, runes and attribute shards get their ";level" form.
     */
    public static @Nullable String of(@Nullable CompoundTag tag) {
        if (tag == null) return null;
        CompoundTag t = tag.contains("id") ? tag : tag.getCompoundOrEmpty("ExtraAttributes");
        String id = t.getStringOr("id", "");
        if (id.isEmpty()) return null;
        if (id.indexOf(';') >= 0) return id;
        // Legacy numeric variants: Hypixel writes "INK_SACK:4", the repo "INK_SACK-4".
        if (id.indexOf(':') > 0) return id.replace(':', '-');
        switch (id) {
            case "PET" -> {
                String pet = petId(t.getStringOr("petInfo", ""));
                if (pet != null) return pet;
            }
            case "ENCHANTED_BOOK" -> {
                String single = single(t.getCompoundOrEmpty("enchantments"));
                if (single != null) return single;
            }
            case "RUNE", "UNIQUE_RUNE" -> {
                String single = single(t.getCompoundOrEmpty("runes"));
                if (single != null) {
                    int semi = single.indexOf(';');
                    return single.substring(0, semi) + "_RUNE" + single.substring(semi);
                }
            }
            case "ATTRIBUTE_SHARD" -> {
                CompoundTag attrs = t.getCompoundOrEmpty("attributes");
                if (attrs.size() == 1) {
                    return "ATTRIBUTE_SHARD_" + attrs.keySet().iterator().next().toUpperCase(Locale.ROOT) + ";1";
                }
            }
            default -> {}
        }
        return id;
    }

    /** "TYPE;rarityIndex" from a petInfo JSON string. */
    private static @Nullable String petId(String petInfo) {
        if (petInfo.isEmpty()) return null;
        try {
            JsonObject o = JsonParser.parseString(petInfo).getAsJsonObject();
            String type = o.get("type").getAsString();
            String tier = o.get("tier").getAsString();
            for (int i = 0; i < RARITIES.length; i++) if (RARITIES[i].equals(tier)) return type + ";" + i;
        } catch (RuntimeException ignored) {
        }
        return null;
    }

    /** "KEY;level" when the compound has exactly one entry. */
    private static @Nullable String single(CompoundTag c) {
        if (c.size() != 1) return null;
        String key = c.keySet().iterator().next();
        return key.toUpperCase(Locale.ROOT) + ";" + c.getIntOr(key, 1);
    }

    /**
     * The argument for Hypixel's /viewrecipe, or null when there isn't a safe one. Books use
     * ENCHANTED_BOOK_NAME_LEVEL (ultimates just NAME); pets, runes and potions their base name.
     */
    public static @Nullable String viewRecipeId(@Nullable CompoundTag tag) {
        if (tag == null) return null;
        String repoId = of(tag);
        if (repoId == null) return null;
        CompoundTag t = tag.contains("id") ? tag : tag.getCompoundOrEmpty("ExtraAttributes");
        String raw = t.getStringOr("id", "");
        int semi = repoId.indexOf(';');
        return switch (raw) {
            case "ENCHANTED_BOOK" -> semi < 0 ? null : repoId.startsWith("ULTIMATE_") ? repoId.substring(0, semi)
                    : "ENCHANTED_BOOK_" + repoId.substring(0, semi) + "_" + repoId.substring(semi + 1);
            case "PET", "RUNE", "UNIQUE_RUNE", "POTION" -> semi < 0 ? repoId : repoId.substring(0, semi);
            case "ATTRIBUTE_SHARD" -> null;
            default -> semi >= 0 ? null : raw.indexOf(':') >= 0 ? raw : repoId;
        };
    }

    /** The number after ';' in a repo id ("ZOMBIE;3" → 3), or -1. */
    public static int levelSuffix(@Nullable String id) {
        if (id == null) return -1;
        int semi = id.lastIndexOf(';');
        if (semi < 0) return -1;
        try {
            return Integer.parseInt(id.substring(semi + 1));
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
