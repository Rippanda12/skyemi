package dev.rippanda12.skyemi.data;

import com.google.common.collect.LinkedHashMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.util.Unit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/**
 * Builds ItemStacks from repo items. Only call after joining a server (item components must be bound).
 * The stack's custom data is the item's ExtraAttributes, so {@link SkyIds#of} reads back the repo id.
 */
public final class SkyStackFactory {
    private static final Logger LOG = LoggerFactory.getLogger("skyemi/data");
    private static final String STAR = "✪";

    private SkyStackFactory() {}

    public static ItemStack build(SkyItem item) {
        CompoundTag nbt = parseNbt(item);
        String model = nbt.getStringOr("ItemModel", "");
        Item base = model.startsWith("minecraft:") ? modern(model) : null;
        if (base == null) base = LegacyItems.resolve(item.minecraftId(), item.damage());
        ItemStack stack = new ItemStack(base);

        CompoundTag extra = nbt.getCompoundOrEmpty("ExtraAttributes").copy();
        if (!extra.contains("id")) extra.putString("id", item.id());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(extra));
        stack.set(DataComponents.CUSTOM_NAME, SkyText.parse(item.displayName()));
        stack.set(DataComponents.LORE, lore(item.lore()));

        if (!model.isEmpty() && !model.startsWith("minecraft:")) {
            Identifier id = Identifier.tryParse(model);
            if (id != null) stack.set(DataComponents.ITEM_MODEL, id);
        }
        if (nbt.contains("SkullOwner") && base == Items.PLAYER_HEAD) {
            ResolvableProfile profile = profile(nbt.getCompoundOrEmpty("SkullOwner"));
            if (profile != null) stack.set(DataComponents.PROFILE, profile);
        }
        CompoundTag display = nbt.getCompoundOrEmpty("display");
        if (display.contains("color")) stack.set(DataComponents.DYED_COLOR, new DyedItemColor(display.getIntOr("color", 0)));
        if (nbt.getList("ench").isPresent()) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        if (nbt.getIntOr("Unbreakable", 0) != 0) stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        hideVanillaTooltip(stack);
        return stack;
    }

    /** The item at a star level: stars appended to the name and "upgrade_level" set. */
    public static ItemStack buildStarred(SkyItem item, int stars) {
        ItemStack stack = build(item);
        if (stars <= 0) return stack;
        stack.set(DataComponents.CUSTOM_NAME, SkyText.parse(item.displayName() + " " + stars(stars)));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("upgrade_level", stars));
        return stack;
    }

    /** Up to five gold stars; past five, master stars turn the first ones red. */
    static String stars(int n) {
        if (n <= 5) return "§6" + STAR.repeat(n);
        int red = Math.min(n - 5, 5);
        return "§c" + STAR.repeat(red) + "§6" + STAR.repeat(5 - red);
    }

    private static Item modern(String id) {
        Identifier rl = Identifier.tryParse(id);
        if (rl == null) return null;
        Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(rl);
        return item == Items.AIR ? null : item;
    }

    private static ItemLore lore(List<String> lines) {
        List<Component> out = new ArrayList<>(lines.size());
        for (String l : lines) out.add(SkyText.parse(l));
        return new ItemLore(out);
    }

    private static ResolvableProfile profile(CompoundTag owner) {
        ListTag textures = owner.getCompoundOrEmpty("Properties").getListOrEmpty("textures");
        if (textures.isEmpty()) return null;
        String value = textures.getCompoundOrEmpty(0).getStringOr("Value", "");
        if (value.isEmpty()) return null;
        UUID uuid;
        try {
            uuid = UUID.fromString(owner.getStringOr("Id", ""));
        } catch (IllegalArgumentException e) {
            uuid = UUID.nameUUIDFromBytes(value.getBytes());
        }
        LinkedHashMultimap<String, Property> props = LinkedHashMultimap.create();
        props.put("textures", new Property("textures", value));
        return ResolvableProfile.createResolved(new GameProfile(uuid, "", new PropertyMap(props)));
    }

    /** Hypixel hides vanilla tooltip parts; do the same. */
    private static void hideVanillaTooltip(ItemStack stack) {
        LinkedHashSet<DataComponentType<?>> hidden = new LinkedHashSet<>(List.of(
                DataComponents.ATTRIBUTE_MODIFIERS, DataComponents.ENCHANTMENTS, DataComponents.UNBREAKABLE,
                DataComponents.DYED_COLOR, DataComponents.POTION_CONTENTS, DataComponents.STORED_ENCHANTMENTS));
        stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, hidden));
    }

    /** The repo's SNBT, with 1.8 list indices ({@code [0:"a",1:"b"]}) removed so the modern parser accepts it. */
    private static final java.util.Map<SkyItem, CompoundTag> PARSED = new java.util.concurrent.ConcurrentHashMap<>();

    /** Drops cached parses (start of each EMI load). */
    public static void clearCache() {
        PARSED.clear();
    }

    /** Parsed SNBT, kept per item (callers only read it; build() copies what it stores). */
    private static CompoundTag parseNbt(SkyItem item) {
        return PARSED.computeIfAbsent(item, i -> {
            if (i.nbt().isEmpty()) return new CompoundTag();
            try {
                return TagParser.parseCompoundFully(stripListIndices(i.nbt()));
            } catch (Exception e) {
                LOG.debug("Bad nbttag for {}: {}", i.id(), e.getMessage());
                return new CompoundTag();
            }
        });
    }

    static String stripListIndices(String s) {
        StringBuilder out = new StringBuilder(s.length());
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quoted) {
                out.append(c);
                if (c == '\\' && i + 1 < s.length()) out.append(s.charAt(++i));
                else if (c == '"') quoted = false;
                continue;
            }
            if (c == '"') quoted = true;
            out.append(c);
            if (c == '[' || c == ',') {
                int j = i + 1;
                while (j < s.length() && Character.isDigit(s.charAt(j))) j++;
                if (j > i + 1 && j < s.length() && s.charAt(j) == ':') i = j;
            }
        }
        return out.toString();
    }
}
