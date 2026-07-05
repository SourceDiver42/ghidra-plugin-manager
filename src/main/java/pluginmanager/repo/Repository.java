package pluginmanager.repo;

import java.io.IOException;
import java.net.URI;

import pluginmanager.config.RepositorySource;
import pluginmanager.model.PluginManifest;
import pluginmanager.model.RepositoryIndex;

/**
 * A single configured repository. Implementations vary by transport
 * (static HTTP index, GitHub releases, etc.) but expose the same shape:
 * a cheap index, then per-plugin manifests.
 */
public interface Repository {

    RepositorySource getSource();

    RepositoryIndex loadIndex() throws IOException;

    PluginManifest loadManifest(RepositoryIndex.Entry entry) throws IOException;

    /**
     * Resolve a possibly-relative reference against a base URL.
     * Absolute URLs pass through untouched, letting an index point at
     * GitHub releases or other external hosts.
     */
    static String resolve(String base, String ref) {
        if (ref == null) return base;
        if (ref.startsWith("http://") || ref.startsWith("https://")) return ref;
        return URI.create(base).resolve(ref).toString();
    }
}
