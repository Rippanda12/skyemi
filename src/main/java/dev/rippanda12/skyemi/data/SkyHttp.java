package dev.rippanda12.skyemi.data;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/** One shared HTTP client, plus "fetch and keep a copy on disk" for small JSON files. */
public final class SkyHttp {
    private static final Logger LOG = LoggerFactory.getLogger("skyemi/data");
    public static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private SkyHttp() {}

    /**
     * The body at {@code url}, saved to {@code cache}. If the fetch fails, the cached copy; null if there is neither.
     * An ETag is kept beside the file so an unchanged file isn't downloaded again.
     */
    public static @Nullable String fetchCached(String url, Path cache) {
        Path etagFile = cache.resolveSibling(cache.getFileName() + ".etag");
        try {
            HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", "skyemi").timeout(Duration.ofSeconds(30));
            if (Files.isRegularFile(cache) && Files.isRegularFile(etagFile)) req.header("If-None-Match", Files.readString(etagFile).trim());
            HttpResponse<String> res = CLIENT.send(req.build(), HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() == 304) return Files.readString(cache);
            if (res.statusCode() == 200) {
                Files.createDirectories(cache.getParent());
                Files.writeString(cache, res.body());
                var etag = res.headers().firstValue("ETag");
                if (etag.isPresent()) Files.writeString(etagFile, etag.get());
                else Files.deleteIfExists(etagFile);
                return res.body();
            }
            LOG.warn("{} returned {}", url, res.statusCode());
        } catch (Exception e) {
            LOG.warn("Fetching {} failed: {}", url, e.toString());
        }
        try {
            return Files.isRegularFile(cache) ? Files.readString(cache) : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** {@code config/skyemi-data/<name>}. */
    public static Path dataFile(String name) {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("skyemi-data").resolve(name);
    }
}
