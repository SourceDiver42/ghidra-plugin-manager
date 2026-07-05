package pluginmanager.repo;

import java.io.IOException;
import java.nio.file.Path;

import pluginmanager.config.RepositorySource;
import pluginmanager.model.ManifestParser;
import pluginmanager.model.PluginManifest;
import pluginmanager.model.RepositoryIndex;
import pluginmanager.net.CachedResource;
import pluginmanager.net.HttpFetcher;

/**
 * Plain HTTP repository -- points at an index.json served over static
 * hosting. Entry paths may be relative or absolute URLs.
 */
public class StaticRepository implements Repository {

    private final RepositorySource source;
    private final Path cacheDir;
    private final HttpFetcher http;

    public StaticRepository(RepositorySource source, Path cacheDir, HttpFetcher http) {
        this.source = source;
        this.cacheDir = cacheDir;
        this.http = http;
    }

    @Override
    public RepositorySource getSource() { return source; }

    @Override
    public RepositoryIndex loadIndex() throws IOException {
        CachedResource cache = new CachedResource(cacheDir.resolve("index.json"));
        HttpFetcher.Result r = http.fetch(source.getUrl(), cache.getEtag(), cache.getLastModified());
        byte[] body = r.body;
        if (body == null) body = cache.readBody();
        else              cache.store(body, r.etag, r.lastModified);
        return ManifestParser.parseIndex(HttpFetcher.utf8(body));
    }

    @Override
    public PluginManifest loadManifest(RepositoryIndex.Entry entry) throws IOException {
        String url = Repository.resolve(source.getUrl(), entry.getPath());
        String safeName = entry.getId().replaceAll("[^A-Za-z0-9._-]", "_") + ".json";
        CachedResource cache = new CachedResource(cacheDir.resolve("plugins").resolve(safeName));
        HttpFetcher.Result r = http.fetch(url, cache.getEtag(), cache.getLastModified());
        byte[] body = r.body;
        if (body == null) body = cache.readBody();
        else              cache.store(body, r.etag, r.lastModified);
        return ManifestParser.parseManifest(HttpFetcher.utf8(body), url);
    }
}
