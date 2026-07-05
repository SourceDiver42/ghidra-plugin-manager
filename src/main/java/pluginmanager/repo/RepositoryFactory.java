package pluginmanager.repo;

import java.nio.file.Path;

import pluginmanager.config.RepositorySource;
import pluginmanager.net.HttpFetcher;

public final class RepositoryFactory {

    private RepositoryFactory() {}

    public static Repository create(RepositorySource src, Path cacheDir, HttpFetcher http) {
        switch (src.getType()) {
            case GITHUB: return new GithubRepository(src, cacheDir, http);
            case STATIC:
            default:     return new StaticRepository(src, cacheDir, http);
        }
    }
}
