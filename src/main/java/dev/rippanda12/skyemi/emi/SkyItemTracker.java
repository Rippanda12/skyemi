package dev.rippanda12.skyemi.emi;

import dev.rippanda12.skyemi.data.SkyConstants;
import dev.rippanda12.skyemi.SkyEmi;
import dev.rippanda12.skyemi.data.SkyItem;
import dev.rippanda12.skyemi.data.SkyIds;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tracks items outside the inventory without SkyOcean: sacks, ender chest / backpack pages,
 * the hunting box and the forge. A Java take on SkyblockAPI's SacksAPI, StorageAPI,
 * AttributeAPI and ForgeAPI (MIT): menus are read when you open them, chat messages keep
 * sacks and the hunting box current in between. Saved per SkyBlock profile to config/skyemi-items/<profile id>.json.
 */
public final class SkyItemTracker {

    private SkyItemTracker() {
    }

    private static final class Store {
        Map<String, Long> sacks = new HashMap<>();
        Map<String, Map<String, Long>> storage = new HashMap<>();
        Map<String, Long> huntingBox = new HashMap<>();
        Map<String, String> forge = new HashMap<>();
        /** Shards syphoned into each attribute (from /am), by shard item id. */
        Map<String, Long> syphoned = new HashMap<>();
        /** Accessory Power from the Accessory Bag item in "Your Bags" (0 = unknown). */
        int accessoryPower;
    }

    private static final Pattern ACCESSORY_POWER = Pattern.compile("^Accessory Power: ([\\d,]+)$");

    public static synchronized int accessoryPower() {
        return store.accessoryPower;
    }

    private static void readBags(List<ItemStack> items) {
        for (ItemStack st : items) {
            if (st.isEmpty() || !ChatFormatting.stripFormatting(st.getHoverName().getString()).startsWith("Accessory Bag")) continue;
            for (String line : lore(st)) {
                Matcher m = ACCESSORY_POWER.matcher(line.trim());
                if (m.matches()) {
                    int mp = Integer.parseInt(m.group(1).replace(",", ""));
                    if (mp != store.accessoryPower) {
                        store.accessoryPower = mp;
                        dirty = true;
                    }
                }
            }
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Store store = new Store();
    private static boolean dirty;
    private static long lastSave;
    private static int tick;

    // SacksAPI
    private static final Pattern SACK_MESSAGE = Pattern.compile("\\[Sacks] (?:(\\+[\\d.,]+) items?,?)?\\s*(?:(-[\\d.,]+) items?)?\\.\\s*\\(.*");
    private static final Pattern SACK_CHANGED = Pattern.compile(" {2}([+-][\\d.,]+) (.+) \\(");
    private static final Pattern SACK_TITLE = Pattern.compile(".* Sack");
    private static final Pattern SACK_AMOUNT = Pattern.compile("Stored: ([\\d,.]+)/.*");
    /** Diffs from recent sack-menu reads, so the "[Sacks]" summary doesn't count them twice. */
    private static final Map<String, long[]> recentSackUpdates = new HashMap<>(); // id -> {diff, time}

    // StorageAPI
    private static final Pattern ENDER_CHEST = Pattern.compile("Ender Chest \\((\\d+)/\\d+\\)");
    private static final Pattern BACKPACK = Pattern.compile(".* Backpack (?:✦ )?\\(Slot #(\\d+)\\)");

    // AttributeAPI
    /** "(1/3) Armor Sets", "(1/2) Equipment Sets", "(1/2) Pets": group 1 is the page (absent on one-page menus). */
    private static final Pattern WARDROBE = Pattern.compile("^(?:\\((\\d+)/\\d+\\) )?Armor Sets$");
    private static final Pattern EQUIPMENT = Pattern.compile("^(?:\\((\\d+)/\\d+\\) )?Equipment Sets$");
    private static final Pattern PETS = Pattern.compile("^(?:\\((\\d+)/\\d+\\) )?Pets$");
    private static final Pattern HUNTING_BOX = Pattern.compile("^(?:\\(\\d+/\\d+\\) )?Hunting Box$");
    private static final Pattern ATTRIBUTE_MENU = Pattern.compile("^(?:\\(\\d+/\\d+\\) )?Attribute Menu$");
    private static final Pattern SYPHON_MORE = Pattern.compile("^Syphon (\\d+) more to level up!.*");
    private static final Map<String, int[]> PER_LEVEL = Map.of(
            "COMMON", new int[]{1, 3, 5, 6, 7, 8, 10, 14, 18, 24}, "UNCOMMON", new int[]{1, 2, 3, 4, 5, 6, 7, 8, 12, 16},
            "RARE", new int[]{1, 2, 3, 3, 4, 4, 5, 6, 8, 12}, "EPIC", new int[]{1, 1, 2, 2, 3, 3, 4, 4, 5, 7},
            "LEGENDARY", new int[]{1, 1, 1, 2, 2, 2, 3, 3, 4, 5});
    private static final Pattern OWNED = Pattern.compile("^Owned: ([\\d,.]+) Shards?$");
    private static final List<Pattern> SHARD_GAIN = List.of(
            Pattern.compile("^(?:You caught|LOOT SHARE!? You received) (?<amount>an?|x?\\d+|\\d+x?) (?<name>.*?) Shards?(?: for assisting .*| from .*)?!$"),
            Pattern.compile("(?:CHARM|SALT|NAGA) You charmed an? (?<name>.*?) and captured (?<amount>\\d+) Shards from it\\."),
            Pattern.compile("You sent (?<amount>an?|\\d+) (?<name>.*?) Shards? to your Hunting Box\\."),
            Pattern.compile("^ .*? CATCH! You caught (?<amount>a) (?<name>.*) Shard!$"),
            Pattern.compile("^ .*? CATCH! You caught (?<name>.*) Shard! x(?<amount>\\d+)$"),
            Pattern.compile("^CAPTURE! You (?:caught an?|found) .+ and (?:gained|as a reward (?:he|she|they|it) gave you) (?<amount>an?|\\d+x) (?<name>.*?) Shard!$"),
            Pattern.compile("^FLOOR DROP! You found (?<name>.*?) Shards? on the ground!(?<amount>)$"),
            Pattern.compile("^SHARD! Your contribution earned you the (?<name>.*?) Shard!(?<amount>)$"));
    private static final Pattern SALT_SINGLE = Pattern.compile("(?:CHARM|SALT|NAGA) You charmed an? (.*?) and captured its Shard\\.");
    private static final Pattern SYPHONED = Pattern.compile("\\+(\\d{1,2}) (.*?) Attribute \\(Level \\d+\\).*");

    // ProfileTracker (SkyGarden): "Profile ID: <uuid>" on every SkyBlock join.
    private static final Pattern PROFILE_ID = Pattern.compile(
            "^(?:Profile ID|You are playing on profile): ([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})");
    private static String profileId;

    /** Current SkyBlock profile id, or null before Hypixel has told us. */
    public static String profileId() {
        return profileId;
    }

    /** "alpha-<profile>" on the Alpha network (same profile ids, separate items), else the profile id. */
    private static String storeKey(String id) {
        var server = Minecraft.getInstance().getCurrentServer();
        boolean alpha = server != null && server.ip != null && server.ip.toLowerCase(Locale.ROOT).contains("alpha");
        return alpha ? "alpha-" + id : id;
    }

    private static synchronized void onProfile(String rawId) {
        String id = storeKey(rawId);
        if (id.equals(profileId)) return;
        if (profileId != null && dirty) save();
        profileId = id;
        store = new Store();
        load();
        SkyEmi.LOGGER.info("SkyEMI items: profile {}", id);
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++tick % 5 == 0) scanScreen(mc);
            if (dirty && System.currentTimeMillis() - lastSave > 5000) save();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) safeChat(message); });
        // Other mods (SkyHanni) may hide lines; still read them.
        ClientReceiveMessageEvents.GAME_CANCELED.register((message, overlay) -> { if (!overlay) safeChat(message); });
    }

    /** Everything tracked outside the inventory, by SkyBlock id. */
    public static synchronized Map<String, Long> amounts() {
        Map<String, Long> out = new HashMap<>(store.sacks);
        for (Map<String, Long> page : store.storage.values()) page.forEach((k, v) -> out.merge(k, v, Long::sum));
        store.huntingBox.forEach((k, v) -> { if (v > 0) out.merge(k, v, Long::sum); });
        for (String id : store.forge.values()) out.merge(id, 1L, Long::sum);
        out.values().removeIf(v -> v <= 0);
        return out;
    }

    private static void safeChat(Component message) {
        try {
            Matcher pm = PROFILE_ID.matcher(ChatFormatting.stripFormatting(message.getString()).strip());
            if (pm.find()) { onProfile(pm.group(1)); return; }
            if (profileId == null) return;
            onChat(message);
        } catch (Exception e) {
            SkyEmi.LOGGER.debug("Item tracker chat parse failed", e);
        }
    }

    // ---------------------------------------------------------------- menus

    private static void scanScreen(Minecraft mc) {
        if (profileId == null) return;
        String title;
        net.minecraft.world.inventory.AbstractContainerMenu menu;
        if (mc.gui.screen() instanceof AbstractContainerScreen<?> screen && (mc.player == null || screen.getMenu() == mc.player.containerMenu)) {
            title = ChatFormatting.stripFormatting(screen.getTitle().getString());
            menu = screen.getMenu();
        } else {
            // SkyStorage opens pages behind its terminal without showing them; read those too.
            String hidden = SkyStorageBridge.hiddenTitle(mc);
            if (hidden == null) return;
            title = ChatFormatting.stripFormatting(hidden);
            menu = mc.player.containerMenu;
        }
        var slots = menu.slots;
        int size = slots.size() - 36;
        if (size <= 0) return;
        List<ItemStack> items = new ArrayList<>(size);
        for (int i = 0; i < size; i++) items.add(slots.get(i).getItem());
        synchronized (SkyItemTracker.class) {
            if (title.equals("Sack of Sacks")) return;
            if (SACK_TITLE.matcher(title).matches() && !title.equals("Runes Sack")) readSack(title, items);
            else if (HUNTING_BOX.matcher(title).matches()) { dump(title, items); readHuntingBox(items); }
            else if (ATTRIBUTE_MENU.matcher(title).matches()) { dump(title, items); readAttributeMenu(items); }
            else if (title.equals("The Forge")) readForge(items);
            else if (title.equals("Your Bags")) readBags(items);
            else if (title.equals("Confirm Fusion")) readConfirmFusion(items);
            else if (WARDROBE.matcher(title).matches()) readSets("wd" + page(WARDROBE, title), items, true);
            else if (EQUIPMENT.matcher(title).matches()) readSets("eq" + page(EQUIPMENT, title), items, false);
            else if (PETS.matcher(title).matches()) readPets("pet" + page(PETS, title), items);
            else {
                Matcher m = ENDER_CHEST.matcher(title);
                if (m.matches()) readPage("ec" + m.group(1), items);
                m = BACKPACK.matcher(title);
                if (m.matches()) readPage("bp" + m.group(1), items);
            }
        }
    }

    private static List<String> lore(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        if (lore == null) return List.of();
        List<String> out = new ArrayList<>();
        for (Component c : lore.lines()) out.add(ChatFormatting.stripFormatting(c.getString()));
        return out;
    }

    private static void readSack(String title, List<ItemStack> items) {
        for (ItemStack stack : items) {
            String id = SkyIds.of(stack);
            if (id == null || stack.isEmpty()) continue;
            List<String> lore = lore(stack);
            if (title.equals("Gemstones Sack")) {
                for (String grade : List.of("Rough", "Flawed", "Fine")) {
                    Pattern p = Pattern.compile(" " + grade + ": ([\\d,.]+) .*");
                    for (String l : lore) {
                        Matcher m = p.matcher(l);
                        if (m.matches()) setSack(id.replace("ROUGH", grade.toUpperCase(Locale.ROOT)), num(m.group(1)));
                    }
                }
                continue;
            }
            for (String l : lore) {
                Matcher m = SACK_AMOUNT.matcher(l);
                if (m.matches()) setSack(id, num(m.group(1)));
            }
        }
    }

    private static void setSack(String id, long amount) {
        long old = store.sacks.getOrDefault(id, 0L);
        if (old == amount) return;
        store.sacks.put(id, amount);
        long[] recent = recentSackUpdates.computeIfAbsent(id, k -> new long[2]);
        recent[0] += amount - old;
        recent[1] = System.currentTimeMillis();
        dirty = true;
    }

    private static void readPage(String key, List<ItemStack> items) {
        Map<String, Long> page = new HashMap<>();
        for (int i = 9; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            String id = stack.isEmpty() ? null : SkyIds.of(stack);
            if (id != null) page.merge(id, (long) stack.getCount(), Long::sum);
        }
        if (!page.equals(store.storage.get(key))) {
            store.storage.put(key, page);
            dirty = true;
        }
    }

    private static String page(Pattern p, String title) {
        Matcher m = p.matcher(title);
        return m.matches() && m.group(1) != null ? m.group(1) : "1";
    }

    /**
     * Wardrobe / equipment page: nine set columns, four piece rows (slots 0-35), the set's status dye under
     * each column (36-44). With {@code skipEquipped} the worn set is left out, since worn armor is already
     * counted live from the player; worn equipment isn't, so it stays.
     */
    private static void readSets(String key, List<ItemStack> items, boolean skipEquipped) {
        if (items.size() < 45) return;
        Map<String, Long> page = new HashMap<>();
        for (int col = 0; col < 9; col++) {
            if (skipEquipped && items.get(36 + col).getHoverName().getString().contains("Equipped")) continue;
            for (int row = 0; row < 4; row++) {
                ItemStack stack = items.get(row * 9 + col);
                String id = stack.isEmpty() ? null : SkyIds.of(stack);
                if (id != null) page.merge(id, (long) stack.getCount(), Long::sum);
            }
        }
        putStorage(key, page);
    }

    /** Pets menu page: every pet shown above the bottom button row, the active pet included. */
    private static void readPets(String key, List<ItemStack> items) {
        Map<String, Long> page = new HashMap<>();
        for (int i = 0; i < Math.min(items.size(), 45); i++) {
            ItemStack stack = items.get(i);
            String id = stack.isEmpty() ? null : SkyIds.of(stack);
            if (id != null && id.indexOf(';') > 0) page.merge(id, 1L, Long::sum);
        }
        putStorage(key, page);
    }

    private static void putStorage(String key, Map<String, Long> page) {
        if (!page.equals(store.storage.get(key))) {
            store.storage.put(key, page);
            dirty = true;
        }
    }

    private static final Set<String> dumped = new HashSet<>();

    /** Logs a few items of a menu once per session (to check how Hypixel names them). */
    private static void dump(String title, List<ItemStack> items) {
        if (!dumped.add(title.replaceAll("\\(\\d+/\\d+\\) ", ""))) return;
        int n = 0;
        for (ItemStack st : items) {
            if (st.isEmpty() || n++ >= 4) continue;
            SkyEmi.LOGGER.info("[tracker] {} item: name='{}' id={} data={} lore={}", title, st.getHoverName().getString(),
                    SkyIds.of(st), st.get(DataComponents.CUSTOM_DATA), lore(st));
        }
    }

    /** Shard item id for a hunting box / attribute menu entry: its SkyBlock id, else its name. */
    public static String shardId(ItemStack stack) {
        String id = SkyIds.of(stack);
        if (id != null && id.startsWith("ATTRIBUTE_SHARD")) return id;
        String name = ChatFormatting.stripFormatting(stack.getHoverName().getString()).trim().toLowerCase(Locale.ROOT);
        String byName = shardNames().get(name);
        if (byName == null) byName = shardNames().get(name.replaceAll("\\s+[ivxlc0-9]+$", "")); // "Accessory Size V"
        return byName;
    }

    private static void readAttributeMenu(List<ItemStack> items) {
        for (int i = 0; i < items.size(); i++) {
            if (i % 9 == 0 || i % 9 == 8) continue; // side borders
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            String id = shardId(stack);
            SkyConstants.Shard data = id == null ? null : byItemId().get(id);
            if (data == null) continue;
            int[] per = PER_LEVEL.get(data.rarity().toUpperCase(Locale.ROOT));
            if (per == null) continue;
            String name = ChatFormatting.stripFormatting(stack.getHoverName().getString()).trim();
            String levelText = name.length() > data.abilityName().length() && name.startsWith(data.abilityName())
                    ? name.substring(data.abilityName().length()).trim() : "";
            int level = roman(levelText);
            long syphoned;
            if (level <= 0) syphoned = 0; // locked / not found
            else {
                long more = -1;
                for (String l : lore(stack)) {
                    Matcher m = SYPHON_MORE.matcher(l);
                    if (m.matches()) more = Long.parseLong(m.group(1));
                }
                syphoned = more < 0 || level >= 10 ? cumulative(per, level) : cumulative(per, level + 1) - more;
            }
            if (!Objects.equals(store.syphoned.put(id, syphoned), syphoned)) dirty = true;
        }
    }

    private static long cumulative(int[] per, int level) {
        long sum = 0;
        for (int i = 0; i < Math.min(level, per.length); i++) sum += per[i];
        return sum;
    }

    private static int roman(String s) {
        if (s.matches("\\d+")) return Integer.parseInt(s);
        Map<Character, Integer> v = Map.of('I', 1, 'V', 5, 'X', 10, 'L', 50, 'C', 100);
        int total = 0, prev = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            Integer cur = v.get(Character.toUpperCase(s.charAt(i)));
            if (cur == null) return 0;
            total += cur < prev ? -cur : cur;
            prev = Math.max(prev, cur);
        }
        return total;
    }

    /** Shards syphoned into each attribute, by shard item id. */
    public static synchronized Map<String, Long> syphoned() {
        return new HashMap<>(store.syphoned);
    }

    /** Forgets Hunting Box counts ("hunting_box") or Attribute Menu progress ("attributes"); called from Shardsmith. */
    public static synchronized void reset(String what) {
        switch (what) {
            case "hunting_box" -> store.huntingBox.clear();
            case "attributes" -> store.syphoned.clear();
            default -> throw new IllegalArgumentException(what);
        }
        dirty = true;
        if (profileId != null) save();
    }

    private static void readHuntingBox(List<ItemStack> items) {
        for (ItemStack stack : items) {
            String id = stack.isEmpty() ? null : shardId(stack);
            if (id == null) continue;
            for (String l : lore(stack)) {
                Matcher m = OWNED.matcher(l);
                if (m.matches() && !Objects.equals(store.huntingBox.put(id, num(m.group(1))), num(m.group(1)))) dirty = true;
            }
        }
    }

    // AttributeAPI DeferredFusion: parents from "Confirm Fusion", applied on "FUSION! You obtained ...".
    private static final Pattern FUSION_OBTAINED = Pattern.compile("FUSION! You obtained (?:an? )?(.*?)(?: x(\\d+))?!.*");
    private static List<Map.Entry<String, Long>> fusionParents = List.of();

    private static void readConfirmFusion(List<ItemStack> items) {
        List<Map.Entry<String, Long>> parents = new ArrayList<>();
        for (int slot : new int[]{12, 14}) {
            if (slot >= items.size()) continue;
            ItemStack st = items.get(slot);
            String id = st.isEmpty() ? null : shardId(st);
            if (id == null) continue;
            long count = Math.max(1, st.getCount());
            SkyConstants.Shard d = byItemId().get(id);
            String fuse = lore(st).stream().filter(l -> l.matches(".*need \\d+.*|.*[Nn]eeds? \\d+ to fuse.*")).findFirst().orElse(null);
            if (fuse != null) {
                Matcher m = Pattern.compile("(\\d+)").matcher(fuse.replaceAll(".*[Nn]eeds? ", ""));
                if (m.find()) count = Long.parseLong(m.group(1));
            }
            parents.add(Map.entry(id, count));
        }
        if (!parents.isEmpty()) fusionParents = parents;
    }

    private static void onFusion(String text) {
        Matcher m = FUSION_OBTAINED.matcher(text);
        if (!m.matches()) return;
        for (var p : fusionParents) store.huntingBox.merge(p.getKey(), -p.getValue(), (x, y) -> Math.max(0, x + y));
        long amount = m.group(2) == null ? 1 : Long.parseLong(m.group(2));
        String name = m.group(1).trim();
        addShard(name.endsWith(" Shard") ? name.substring(0, name.length() - 6) : name, amount);
        dirty = true;
    }

    private static void readForge(List<ItemStack> items) {
        Map<String, String> forge = new HashMap<>();
        for (int i = 9; i < Math.min(items.size(), 17); i++) {
            String id = items.get(i).isEmpty() ? null : SkyIds.of(items.get(i));
            boolean forging = lore(items.get(i)).stream().anyMatch(l -> l.startsWith("Time Remaining:") || l.contains("Click to Claim"));
            if (id != null && forging) forge.put(String.valueOf(i - 9), id);
        }
        if (!forge.equals(store.forge)) {
            store.forge = forge;
            dirty = true;
        }
    }

    // ---------------------------------------------------------------- chat

    private static void onChat(Component message) {
        String text = ChatFormatting.stripFormatting(message.getString());
        synchronized (SkyItemTracker.class) {
            if (SACK_MESSAGE.matcher(text).matches()) { onSackMessage(message); return; }
            if (text.startsWith("FUSION!")) { onFusion(text); return; }
            for (Pattern p : SHARD_GAIN) {
                Matcher m = p.matcher(text);
                if (m.matches()) { addShard(m.group("name"), amount(m.group("amount"))); return; }
            }
            Matcher m = SALT_SINGLE.matcher(text);
            if (m.matches()) { addShard(m.group(1), 1); return; }
            m = SYPHONED.matcher(text);
            if (m.matches()) addShard(m.group(2), -Long.parseLong(m.group(1)));
        }
    }

    private static long amount(String s) {
        if (s == null || s.isEmpty() || s.startsWith("a")) return 1;
        String d = s.replaceAll("\\D", "");
        return d.isEmpty() ? 1 : Long.parseLong(d);
    }

    private static void onSackMessage(Component message) {
        List<String> lines = new ArrayList<>();
        collectHover(message, lines);
        long now = System.currentTimeMillis();
        recentSackUpdates.values().removeIf(r -> now - r[1] > 30_000);
        Map<String, String> byName = itemNames();
        for (String line : lines) {
            Matcher m = SACK_CHANGED.matcher(line);
            if (!m.find()) continue;
            String id = byName.get(m.group(2).trim().toLowerCase(Locale.ROOT));
            if (id == null) continue;
            long diff = Long.parseLong(m.group(1).replace("+", "").replace(",", "").replace(".", ""));
            long[] recent = recentSackUpdates.get(id);
            if (recent != null) diff -= recent[0];
            if (diff == 0) continue;
            store.sacks.merge(id, diff, (x, y) -> Math.max(0, x + y));
            dirty = true;
        }
        recentSackUpdates.clear();
    }

    private static void collectHover(Component c, List<String> out) {
        if (c.getStyle().getHoverEvent() instanceof HoverEvent.ShowText(Component value)) {
            for (String l : ChatFormatting.stripFormatting(value.getString()).split("\n")) out.add(l);
        }
        for (Component s : c.getSiblings()) collectHover(s, out);
    }

    private static void addShard(String name, long amount) {
        String id = shardNames().get(name.trim().toLowerCase(Locale.ROOT));
        if (id == null) return;
        store.huntingBox.merge(id, amount, Long::sum);
        dirty = true;
    }

    // ---------------------------------------------------------------- names

    private static Map<String, String> itemNames, shardNames;
    private static Map<String, SkyConstants.Shard> byItemId;

    private static Map<String, SkyConstants.Shard> byItemId() {
        if (byItemId == null && SkyConstants.get() != null) {
            Map<String, SkyConstants.Shard> m = new HashMap<>();
            for (SkyConstants.Shard s : SkyConstants.get().shards().values()) m.put(s.internalName(), s);
            byItemId = m;
        }
        return byItemId == null ? Map.of() : byItemId;
    }

    /** Item display name (lowercase, no colors) → SkyBlock id. */
    private static Map<String, String> itemNames() {
        if (itemNames == null && dev.rippanda12.skyemi.data.SkyData.ready()) {
            Map<String, String> m = new HashMap<>();
            for (SkyItem item : dev.rippanda12.skyemi.data.SkyData.items().listed()) {
                String n = ChatFormatting.stripFormatting(item.displayName());
                if (n != null) m.putIfAbsent(n.trim().toLowerCase(Locale.ROOT), item.id());
            }
            itemNames = m;
        }
        return itemNames == null ? Map.of() : itemNames;
    }

    /** Shard name ("Grove", "Grove Shard") or attribute name → shard item id. */
    private static Map<String, String> shardNames() {
        if (shardNames == null && SkyConstants.get() != null) {
            Map<String, String> m = new HashMap<>();
            for (SkyConstants.Shard s : SkyConstants.get().shards().values()) {
                String n = s.shardName().toLowerCase(Locale.ROOT);
                m.put(n, s.internalName());
                m.put(n + " shard", s.internalName());
                m.putIfAbsent(s.abilityName().toLowerCase(Locale.ROOT), s.internalName());
            }
            shardNames = m;
        }
        return shardNames == null ? Map.of() : shardNames;
    }

    private static long num(String s) {
        try {
            return Long.parseLong(s.replace(",", "").replace(".", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ---------------------------------------------------------------- persistence

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("skyemi-items").resolve(profileId + ".json");
    }

    private static void load() {
        if (profileId == null) return;
        try {
            Path f = file(), legacy = FabricLoader.getInstance().getConfigDir().resolve("skyemi-items.json");
            boolean adopt = !Files.exists(f) && Files.exists(legacy) && !profileId.startsWith("alpha-");
            if (adopt) f = legacy; // pre-profile file: adopt once, then write it to this profile
            if (Files.exists(f)) {
                Store s = GSON.fromJson(Files.readString(f), Store.class);
                if (s != null) {
                    if (s.sacks == null) s.sacks = new HashMap<>();
                    if (s.storage == null) s.storage = new HashMap<>();
                    if (s.huntingBox == null) s.huntingBox = new HashMap<>();
                    if (s.forge == null) s.forge = new HashMap<>();
                    if (s.syphoned == null) s.syphoned = new HashMap<>();
                    s.sacks.values().removeIf(v -> v < 0);
                    store = s;
                    if (adopt) {
                        dirty = true;
                        Files.move(legacy, legacy.resolveSibling("skyemi-items.json.migrated"));
                    }
                }
            }
        } catch (Exception e) {
            SkyEmi.LOGGER.warn("Couldn't read skyemi-items.json", e);
        }
    }

    private static synchronized void save() {
        dirty = false;
        lastSave = System.currentTimeMillis();
        if (profileId == null) return;
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(store));
        } catch (Exception e) {
            SkyEmi.LOGGER.warn("Couldn't save skyemi-items.json", e);
        }
    }
}
