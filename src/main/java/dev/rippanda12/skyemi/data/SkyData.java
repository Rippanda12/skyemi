package dev.rippanda12.skyemi.data;

import com.google.gson.JsonElement;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Loads the NEU repo once per game session. With a cached zip it reads that and checks for an update in
 * the background (used next start). Without one it downloads first.
 */
public final class SkyData {
    private static final Logger LOG = LoggerFactory.getLogger("skyemi/data");

    private static volatile SkyItemIndex items;
    private static volatile Map<String, JsonElement> constants = Map.of();
    private static CompletableFuture<SkyItemIndex> loading;

    private SkyData() {}

    public static synchronized CompletableFuture<SkyItemIndex> load() {
        if (loading != null) return loading;
        RepoFetcher fetcher = new RepoFetcher(FabricLoader.getInstance().getConfigDir().resolve("skyemi-data"));
        loading = CompletableFuture.supplyAsync(() -> {
            try {
                long t0 = System.nanoTime();
                fetcher.promotePending();
                String local = fetcher.localVersion().orElse(null);
                String sha = local;
                if (local == null) {
                    sha = fetcher.remoteVersion();
                    fetcher.download(sha, true);
                }
                RepoReader.Result r = RepoReader.read(fetcher.zip());
                constants = Collections.unmodifiableMap(r.constants());
                items = new SkyItemIndex(r.items(), sha);
                LOG.info("NEU repo {}: {} items, {} constants in {} ms", sha.substring(0, 7), items.size(),
                        constants.size(), (System.nanoTime() - t0) / 1_000_000);
                if (local != null) checkForUpdate(fetcher, local);
                return items;
            } catch (Exception e) {
                LOG.error("Could not load NEU repo", e);
                throw new RuntimeException(e);
            }
        }, runnable -> Thread.ofVirtual().name("skyemi-data").start(runnable));
        return loading;
    }

    private static void checkForUpdate(RepoFetcher fetcher, String local) {
        Thread.ofVirtual().name("skyemi-data-update").start(() -> {
            try {
                String remote = fetcher.remoteVersion();
                if (!remote.equals(local)) fetcher.download(remote, false);
            } catch (Exception e) {
                LOG.warn("NEU repo update check failed: {}", e.toString());
            }
        });
    }

    public static boolean ready() { return items != null; }
    public static @Nullable SkyItemIndex items() { return items; }
    public static Map<String, JsonElement> constants() { return constants; }
}
