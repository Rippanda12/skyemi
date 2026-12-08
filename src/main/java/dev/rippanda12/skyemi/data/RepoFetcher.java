package dev.rippanda12.skyemi.data;

import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Optional;

/**
 * Keeps one zip of the NEU repo in {@code config/skyemi-data/}. {@code repo.zip} is what this session
 * reads; a newer commit is downloaded to {@code repo-next.zip} and swapped in at the next start.
 */
public final class RepoFetcher {
    private static final Logger LOG = LoggerFactory.getLogger("skyemi/data");
    private static final String REPO = "NotEnoughUpdates/NotEnoughUpdates-REPO";
    private static final String BRANCH = "master";

    private final Path dir;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public RepoFetcher(Path dir) {
        this.dir = dir;
    }

    public Path zip() { return dir.resolve("repo.zip"); }
    private Path next() { return dir.resolve("repo-next.zip"); }
    private Path versionFile(Path zip) { return dir.resolve(zip.getFileName() + ".sha"); }

    /** Commit of the zip on disk, if there is one. */
    public Optional<String> localVersion() {
        try {
            Path f = versionFile(zip());
            return Files.isRegularFile(zip()) && Files.isRegularFile(f) ? Optional.of(Files.readString(f).trim()) : Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** Promotes a download finished in an earlier session. Call before reading. */
    public void promotePending() throws IOException {
        if (!Files.isRegularFile(next()) || !Files.isRegularFile(versionFile(next()))) return;
        Files.move(next(), zip(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        Files.move(versionFile(next()), versionFile(zip()), StandardCopyOption.REPLACE_EXISTING);
        LOG.info("Using NEU repo update {}", localVersion().orElse("?"));
    }

    /** Latest commit on the branch, from the GitHub API. */
    public String remoteVersion() throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/" + REPO + "/commits/" + BRANCH))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "skyemi")
                .timeout(Duration.ofSeconds(20))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) throw new IOException("GitHub API " + res.statusCode());
        return JsonParser.parseString(res.body()).getAsJsonObject().get("sha").getAsString();
    }

    /** Downloads a commit. {@code now} writes repo.zip; otherwise repo-next.zip for the next start. */
    public void download(String sha, boolean now) throws IOException, InterruptedException {
        Files.createDirectories(dir);
        Path target = now ? zip() : next();
        Path tmp = dir.resolve(target.getFileName() + ".part");
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://github.com/" + REPO + "/archive/" + sha + ".zip"))
                .header("User-Agent", "skyemi")
                .timeout(Duration.ofMinutes(5))
                .build();
        HttpResponse<Path> res = http.send(req, HttpResponse.BodyHandlers.ofFile(tmp));
        if (res.statusCode() != 200) {
            Files.deleteIfExists(tmp);
            throw new IOException("Repo download " + res.statusCode());
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        Files.writeString(versionFile(target), sha);
        LOG.info("Downloaded NEU repo {} ({} KiB){}", sha.substring(0, 7), Files.size(target) / 1024, now ? "" : "; used next start");
    }
}
