package dev.rippanda12.skyemi.data;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

/** All NEU items by SkyBlock id. Immutable once built. */
public final class SkyItemIndex {
    private final Map<String, SkyItem> byId;
    private final String repoVersion;

    SkyItemIndex(Map<String, SkyItem> byId, String repoVersion) {
        this.byId = Collections.unmodifiableMap(byId);
        this.repoVersion = repoVersion;
    }

    public @Nullable SkyItem get(@Nullable String id) {
        return id == null ? null : byId.get(id);
    }

    public Optional<SkyItem> find(@Nullable String id) {
        return Optional.ofNullable(get(id));
    }

    public Collection<SkyItem> all() {
        return byId.values();
    }

    /**
     * Items to show: all of them except an "X_ITEM" copy when "X" also exists
     * (the repo has both CARROT and CARROT_ITEM, for example). Lookups still find either.
     */
    public List<SkyItem> listed() {
        List<SkyItem> out = new ArrayList<>(byId.size());
        for (SkyItem item : byId.values()) {
            String id = item.id();
            if (id.endsWith("_ITEM") && byId.containsKey(id.substring(0, id.length() - 5))) continue;
            out.add(item);
        }
        return out;
    }

    public int size() {
        return byId.size();
    }

    /** The repo commit this index was read from. */
    public String repoVersion() {
        return repoVersion;
    }
}
