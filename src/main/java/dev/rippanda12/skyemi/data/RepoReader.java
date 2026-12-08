package dev.rippanda12.skyemi.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Reads a GitHub archive of the NEU repo: {@code <root>/items/*.json} and {@code <root>/constants/*.json}. */
public final class RepoReader {
    private static final Logger LOG = LoggerFactory.getLogger("skyemi/data");

    public record Result(Map<String, SkyItem> items, Map<String, JsonElement> constants) {}

    public static Result read(Path zipPath) throws IOException {
        Map<String, SkyItem> items = new HashMap<>(8192);
        Map<String, JsonElement> constants = new HashMap<>();
        int bad = 0;
        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry e = entries.nextElement();
                if (e.isDirectory() || !e.getName().endsWith(".json")) continue;
                // GitHub archives wrap everything in one "<repo>-<sha>/" folder.
                String name = e.getName().substring(e.getName().indexOf('/') + 1);
                boolean item = name.startsWith("items/") && name.indexOf('/', 6) < 0;
                boolean constant = name.startsWith("constants/");
                if (!item && !constant) continue;
                JsonElement json;
                try (var in = new InputStreamReader(zip.getInputStream(e), StandardCharsets.UTF_8)) {
                    json = JsonParser.parseReader(in);
                } catch (Exception ex) {
                    bad++;
                    continue;
                }
                if (constant) {
                    constants.put(name.substring("constants/".length(), name.length() - 5), json);
                } else if (json.isJsonObject()) {
                    SkyItem it = item(json.getAsJsonObject());
                    if (it != null) items.put(it.id(), it);
                    else bad++;
                }
            }
        }
        if (bad > 0) LOG.warn("Skipped {} unreadable repo files", bad);
        return new Result(items, constants);
    }

    private static SkyItem item(JsonObject o) {
        String id = str(o, "internalname");
        if (id == null || id.isEmpty()) return null;
        List<JsonObject> recipes = new ArrayList<>(1);
        // "recipe" is the legacy 3x3 crafting grid (A1..C3); "recipes" is the typed list.
        if (o.get("recipe") instanceof JsonObject grid) {
            JsonObject r = grid.deepCopy();
            r.addProperty("type", "crafting");
            recipes.add(r);
        }
        if (o.get("recipes") instanceof JsonArray arr) {
            for (JsonElement r : arr) if (r instanceof JsonObject ro) recipes.add(ro);
        }
        return new SkyItem(
                id,
                orElse(str(o, "itemid"), "minecraft:stone"),
                o.has("damage") ? o.get("damage").getAsInt() : 0,
                orElse(str(o, "displayname"), id),
                strings(o, "lore"),
                orElse(str(o, "nbttag"), ""),
                orElse(str(o, "crafttext"), ""),
                orElse(str(o, "infoType"), ""),
                strings(o, "info"),
                List.copyOf(recipes),
                str(o, "slayer_req"),
                o.has("vanilla") && o.get("vanilla").getAsBoolean(),
                str(o, "island"),
                num(o, "x"), num(o, "y"), num(o, "z"));
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
    }

    private static int num(JsonObject o, String k) {
        JsonElement e = o.get(k);
        try { return e != null && e.isJsonPrimitive() ? e.getAsInt() : 0; } catch (NumberFormatException ex) { return 0; }
    }

    private static List<String> strings(JsonObject o, String k) {
        if (!(o.get(k) instanceof JsonArray arr)) return List.of();
        List<String> out = new ArrayList<>(arr.size());
        for (JsonElement e : arr) if (e.isJsonPrimitive()) out.add(e.getAsString());
        return List.copyOf(out);
    }

    private static String orElse(String s, String d) {
        return s != null ? s : d;
    }
}
