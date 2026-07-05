package pluginmanager.repo;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;

import pluginmanager.config.RepositorySource;
import pluginmanager.model.ManifestParser;
import pluginmanager.model.PluginManifest;
import pluginmanager.model.RepositoryIndex;
import pluginmanager.net.CachedResource;
import pluginmanager.net.HttpFetcher;

/**
 * A single configured repository. Handles fetching the top-level index and
 * per-plugin manifests, with disk-backed ETag caching.
 */
public class Repository {

    private final RepositorySource source;
    private final Path cacheDir;
    private final HttpFetcher http;

    public Repository(RepositorySource source, Path cacheDir, HttpFetcher http) {
        this.source = source;
        this.cacheDir = cacheDir;
        this.http = http;
    }

    public RepositorySource getSource() { return source; }

    /**
     * Fetches the repository index, using the on-disk cache when the server
     * responds 304.
     */
    public RepositoryIndex loadIndex() throws IOException {
        CachedResource cache = new CachedResource(cacheDir.resolve("index.json"));
        HttpFetcher.Result r = http.fetch(source.getUrl(), cache.getEtag(), cache.getLastModified());
        byte[] body = r.body;
        if (body == null) body = cache.readBody();
        else              cache.store(body, r.etag, r.lastModified);
        return ManifestParser.parseIndex(HttpFetcher.utf8(body));
    }

    public PluginManifest loadManifest(RepositoryIndex.Entry entry) throws IOException {
        String url = resolve(source.getUrl(), entry.getPath());
        String safeName = entry.getId().replaceAll("[^A-Za-z0-9._-]", "_") + ".json";
        CachedResource cache = new CachedResource(cacheDir.resolve("plugins").resolve(safeName));
        HttpFetcher.Result r = http.fetch(url, cache.getEtag(), cache.getLastModified());
        byte[] body = r.body;
        if (body == null) body = cache.readBody();
        else              cache.store(body, r.etag, r.lastModified);
        return ManifestParser.parseManifest(HttpFetcher.utf8(body));
    }

    /**
     * Resolve a possibly-relative reference against a base URL.
     * Absolute URLs (http/https) pass through untouched, allowing an
     * index to point at GitHub releases or other external hosts.
     */
    public static String resolve(String base, String ref) {
        if (ref == null) return base;
        if (ref.startsWith("http://") || ref.startsWith("https://")) return ref;
        return URI.create(base).resolve(ref).toString();
    }
}
