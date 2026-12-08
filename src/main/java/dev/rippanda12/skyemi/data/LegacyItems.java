package dev.rippanda12.skyemi.data;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Map;

/** Maps the repo's 1.8 item ids and damage values to modern items. */
final class LegacyItems {
    private LegacyItems() {}

    private static final String[] COLORS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
    /** 1.8 dye damage runs backwards from wool colors, with four special items. */
    private static final String[] DYES = {"ink_sac", "red_dye", "green_dye", "cocoa_beans", "lapis_lazuli", "purple_dye",
            "cyan_dye", "light_gray_dye", "gray_dye", "pink_dye", "lime_dye", "yellow_dye", "light_blue_dye",
            "magenta_dye", "orange_dye", "bone_meal"};
    private static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};

    private static final Map<String, String> RENAMES = Map.ofEntries(
            Map.entry("deadbush", "dead_bush"), Map.entry("noteblock", "note_block"), Map.entry("mob_spawner", "spawner"),
            Map.entry("boat", "oak_boat"), Map.entry("monster_egg", "infested_stone"), Map.entry("firework_charge", "firework_star"),
            Map.entry("fireworks", "firework_rocket"), Map.entry("yellow_flower", "dandelion"), Map.entry("waterlily", "lily_pad"),
            Map.entry("reeds", "sugar_cane"), Map.entry("melon", "melon_slice"), Map.entry("melon_block", "melon"),
            Map.entry("speckled_melon", "glistering_melon_slice"), Map.entry("web", "cobweb"), Map.entry("slime", "slime_block"),
            Map.entry("netherbrick", "nether_brick"), Map.entry("lit_pumpkin", "jack_o_lantern"), Map.entry("brick_block", "bricks"),
            Map.entry("fence", "oak_fence"), Map.entry("fence_gate", "oak_fence_gate"), Map.entry("trapdoor", "oak_trapdoor"),
            Map.entry("wooden_door", "oak_door"), Map.entry("snow", "snow_block"), Map.entry("record_13", "music_disc_13"),
            Map.entry("record_cat", "music_disc_cat"), Map.entry("record_blocks", "music_disc_blocks"),
            Map.entry("record_mall", "music_disc_mall"), Map.entry("record_mellohi", "music_disc_mellohi"),
            Map.entry("record_stal", "music_disc_stal"), Map.entry("record_strad", "music_disc_strad"),
            Map.entry("record_ward", "music_disc_ward"), Map.entry("record_11", "music_disc_11"),
            Map.entry("stone_slab2", "red_sandstone_slab"), Map.entry("grass", "grass_block"), Map.entry("bed", "red_bed"),
            Map.entry("red_mushroom_block", "red_mushroom_block"), Map.entry("nether_brick_fence", "nether_brick_fence"),
            Map.entry("cooked_fish", "cooked_cod"), Map.entry("fish", "cod"), Map.entry("chest_minecart", "chest_minecart"));

    static Item resolve(String itemId, int damage) {
        String path = itemId.startsWith("minecraft:") ? itemId.substring(10) : itemId;
        String modern = switch (path) {
            case "skull" -> switch (damage) {
                case 0 -> "skeleton_skull"; case 1 -> "wither_skeleton_skull"; case 2 -> "zombie_head";
                case 4 -> "creeper_head"; case 5 -> "dragon_head"; default -> "player_head";
            };
            case "dye" -> DYES[damage & 15];
            case "wool", "carpet", "stained_glass", "stained_glass_pane", "banner" -> COLORS[damage & 15] + "_" + path;
            case "stained_hardened_clay" -> COLORS[damage & 15] + "_terracotta";
            case "log" -> WOODS[damage & 3] + "_log";
            case "log2" -> WOODS[4 + (damage & 1)] + "_log";
            case "leaves" -> WOODS[damage & 3] + "_leaves";
            case "leaves2" -> WOODS[4 + (damage & 1)] + "_leaves";
            case "planks" -> WOODS[Math.min(damage, 5)] + "_planks";
            case "sapling" -> WOODS[Math.min(damage, 5)] + "_sapling";
            case "wooden_slab" -> WOODS[Math.min(damage, 5)] + "_slab";
            case "red_flower" -> new String[]{"poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip",
                    "white_tulip", "pink_tulip", "oxeye_daisy"}[Math.min(damage, 8)];
            case "double_plant" -> new String[]{"sunflower", "lilac", "tall_grass", "large_fern", "rose_bush", "peony"}[Math.min(damage, 5)];
            case "tallgrass" -> damage == 2 ? "fern" : damage == 0 ? "dead_bush" : "short_grass";
            case "fish" -> new String[]{"cod", "salmon", "tropical_fish", "pufferfish"}[damage & 3];
            case "cooked_fish" -> damage == 1 ? "cooked_salmon" : "cooked_cod";
            case "coal" -> damage == 1 ? "charcoal" : "coal";
            case "golden_apple" -> damage == 1 ? "enchanted_golden_apple" : "golden_apple";
            case "sponge" -> damage == 1 ? "wet_sponge" : "sponge";
            case "sand" -> damage == 1 ? "red_sand" : "sand";
            case "dirt" -> damage == 1 ? "coarse_dirt" : damage == 2 ? "podzol" : "dirt";
            case "stone" -> new String[]{"stone", "granite", "polished_granite", "diorite", "polished_diorite", "andesite",
                    "polished_andesite"}[Math.min(damage, 6)];
            case "sandstone" -> new String[]{"sandstone", "chiseled_sandstone", "cut_sandstone"}[Math.min(damage, 2)];
            case "red_sandstone" -> new String[]{"red_sandstone", "chiseled_red_sandstone", "cut_red_sandstone"}[Math.min(damage, 2)];
            case "quartz_block" -> new String[]{"quartz_block", "chiseled_quartz_block", "quartz_pillar"}[Math.min(damage, 2)];
            case "prismarine" -> new String[]{"prismarine", "prismarine_bricks", "dark_prismarine"}[Math.min(damage, 2)];
            case "stone_slab" -> new String[]{"smooth_stone_slab", "sandstone_slab", "oak_slab", "cobblestone_slab",
                    "brick_slab", "stone_brick_slab", "nether_brick_slab", "quartz_slab"}[damage & 7];
            case "potion" -> (damage & 16384) != 0 ? "splash_potion" : "potion";
            case "spawn_egg" -> "polar_bear_spawn_egg";
            default -> RENAMES.getOrDefault(path, path);
        };
        Identifier id = Identifier.tryParse("minecraft:" + modern);
        Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id);
        return item == Items.AIR ? Items.PAPER : item;
    }
}
