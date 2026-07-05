package pluginmanager.repo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import pluginmanager.config.RepositorySource;
import pluginmanager.model.ManifestParser;
import pluginmanager.model.PluginManifest;
import pluginmanager.model.PluginVersion;
import pluginmanager.model.RepositoryIndex;
import pluginmanager.net.CachedResource;
import pluginmanager.net.HttpFetcher;
import pluginmanager.version.Semver;

/**
 * Virtual repository backed by the GitHub Releases API. Walks each release,
 * looks for a {@code ghidra-manifest.json} (or {@code ghidra-manifest-*.json}
 * for multi-plugin repos) sidecar asset, and synthesizes a plugin manifest.
 *
 * URL accepts any of:
 *   https://github.com/owner/repo
 *   https://github.com/owner/repo/
 *   owner/repo
 */
public class GithubRepository implements Repository {

    private static final Pattern SIDECAR = Pattern.compile("^ghidra-manifest(?:-(.+))?\\.json$");
    private static final Pattern GH_URL = Pattern.compile("(?:https?://github\\.com/)?([^/]+)/([^/]+?)/?$");

    private final RepositorySource source;
    private final Path cacheDir;
    private final HttpFetcher http;
    private final String owner;
    private final String repo;

    private final Map<String, PluginManifest> manifestsById = new HashMap<>();

    public GithubRepository(RepositorySource source, Path cacheDir, HttpFetcher http) {
        this.source = source;
        this.cacheDir = cacheDir;
        this.http = http;
        Matcher m = GH_URL.matcher(source.getUrl().trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("not a github repo url: " + source.getUrl());
        }
        this.owner = m.group(1);
        this.repo = m.group(2);
    }

    @Override
    public RepositorySource getSource() { return source; }

    @Override
    public RepositoryIndex loadIndex() throws IOException {
        List<Release> releases = fetchReleases();
        Map<String, List<PluginVersion>> byId = new HashMap<>();
        Map<String, JsonObject> firstMetaById = new HashMap<>();

        for (Release rel : releases) {
            for (Asset a : rel.assets) {
                Matcher m = SIDECAR.matcher(a.name);
                if (!m.matches()) continue;
                try {
                    byte[] body = downloadSidecar(rel.tag, a);
                    JsonObject o = JsonParser.parseString(HttpFetcher.utf8(body)).getAsJsonObject();
                    PluginManifest slice = ManifestParser.parseManifest(HttpFetcher.utf8(body), a.downloadUrl);
                    if (slice.getVersions().isEmpty()) continue;

                    String id = slice.getId();
                    firstMetaById.putIfAbsent(id, o);
                    byId.computeIfAbsent(id, k -> new ArrayList<>())
                        .addAll(slice.getVersions());
                } catch (Exception e) {
                    System.err.println("skip asset " + a.name + " in " + rel.tag
                        + ": " + e.getMessage());
                }
            }
        }

        manifestsById.clear();
        List<RepositoryIndex.Entry> entries = new ArrayList<>();
        for (var e : byId.entrySet()) {
            String id = e.getKey();
            List<PluginVersion> versions = e.getValue();
            versions.sort((a, b) -> Semver.parse(b.getVersion()).compareTo(Semver.parse(a.getVersion())));
            JsonObject meta = firstMetaById.get(id);

            PluginManifest full = new PluginManifest(
                id,
                getString(meta, "name", id),
                getString(meta, "description", ""),
                getString(meta, "author", ""),
                getString(meta, "homepage", "https://github.com/" + owner + "/" + repo),
                getString(meta, "license", ""),
                versions);
            manifestsById.put(id, full);
            entries.add(new RepositoryIndex.Entry(id, versions.get(0).getVersion(), id));
        }

        return new RepositoryIndex(1, source.getName(),
            releases.isEmpty() ? "" : releases.get(0).publishedAt, entries);
    }

    @Override
    public PluginManifest loadManifest(RepositoryIndex.Entry entry) throws IOException {
        PluginManifest m = manifestsById.get(entry.getId());
        if (m == null) {
            loadIndex();
            m = manifestsById.get(entry.getId());
        }
        if (m == null) throw new IOException("no manifest for " + entry.getId());
        return m;
    }

    private List<Release> fetchReleases() throws IOException {
        String url = "https://api.github.com/repos/" + owner + "/" + repo + "/releases?per_page=100";
        CachedResource cache = new CachedResource(cacheDir.resolve("releases.json"));
        HttpFetcher.Result r = http.fetch(url, cache.getEtag(), cache.getLastModified());
        byte[] body = r.body;
        if (body == null) body = cache.readBody();
        else              cache.store(body, r.etag, r.lastModified);
        if (body == null) return List.of();

        JsonArray arr = JsonParser.parseString(HttpFetcher.utf8(body)).getAsJsonArray();
        List<Release> out = new ArrayList<>();
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            String tag = o.get("tag_name").getAsString();
            boolean prerelease = o.has("prerelease") && o.get("prerelease").getAsBoolean();
            String publishedAt = o.has("published_at") && !o.get("published_at").isJsonNull()
                ? o.get("published_at").getAsString() : "";
            List<Asset> assets = new ArrayList<>();
            if (o.has("assets")) {
                for (JsonElement ae : o.getAsJsonArray("assets")) {
                    JsonObject a = ae.getAsJsonObject();
                    assets.add(new Asset(
                        a.get("name").getAsString(),
                        a.get("browser_download_url").getAsString()));
                }
            }
            out.add(new Release(tag, prerelease, publishedAt, assets));
        }
        return out;
    }

    private byte[] downloadSidecar(String tag, Asset asset) throws IOException {
        String safe = (tag + "_" + asset.name).replaceAll("[^A-Za-z0-9._-]", "_");
        CachedResource cache = new CachedResource(cacheDir.resolve("sidecars").resolve(safe));
        HttpFetcher.Result r = http.fetch(asset.downloadUrl, cache.getEtag(), cache.getLastModified());
        byte[] body = r.body;
        if (body == null) body = cache.readBody();
        else              cache.store(body, r.etag, r.lastModified);
        return body;
    }

    private static String getString(JsonObject o, String k, String d) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : d;
    }

    private static class Release {
        final String tag;
        final boolean prerelease;
        final String publishedAt;
        final List<Asset> assets;
        Release(String tag, boolean prerelease, String publishedAt, List<Asset> assets) {
            this.tag = tag;
            this.prerelease = prerelease;
            this.publishedAt = publishedAt;
            this.assets = assets;
        }
    }

    private static class Asset {
        final String name;
        final String downloadUrl;
        Asset(String name, String downloadUrl) {
            this.name = name;
            this.downloadUrl = downloadUrl;
        }
    }
}
