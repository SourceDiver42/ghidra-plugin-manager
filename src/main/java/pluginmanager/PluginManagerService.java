package pluginmanager;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import pluginmanager.config.RepositorySource;
import pluginmanager.config.SourcesConfig;
import pluginmanager.install.PluginInstaller;
import pluginmanager.model.PluginVersion;
import pluginmanager.net.HttpFetcher;
import pluginmanager.repo.Repository;
import pluginmanager.repo.RepositoryFactory;
import pluginmanager.state.InstalledRegistry;
import pluginmanager.update.UpdateChecker;
import pluginmanager.version.CompatibilityResolver;

/**
 * Composition root. Repository list and channel selection are mutable so the
 * UI can add repos or flip channels without a Ghidra restart.
 */
public class PluginManagerService {

    private final String ghidraVersion;
    private final HttpFetcher http;
    private final InstalledRegistry installed;
    private final PluginInstaller installer;
    private final List<Repository> repositories = new ArrayList<>();

    private CompatibilityResolver resolver;
    private UpdateChecker updateChecker;
    private boolean allowBeta;

    public PluginManagerService(String ghidraVersion) throws IOException {
        this.ghidraVersion = ghidraVersion;
        this.http = new HttpFetcher(5000, 15000);

        this.installed = new InstalledRegistry(PluginManagerPaths.installedFile());
        this.installed.load();

        Path extensionsDir = Paths.get(System.getProperty("user.home"),
            ".ghidra", "extensions");
        Path downloads = PluginManagerPaths.root().resolve("downloads");
        this.installer = new PluginInstaller(http, extensionsDir, downloads, installed);

        reloadSources();
    }

    /**
     * Re-reads sources.list from disk and rebuilds the repository list plus
     * the update checker.
     */
    public synchronized void reloadSources() throws IOException {
        SourcesConfig sources = SourcesConfig.load(PluginManagerPaths.sourcesFile());
        repositories.clear();
        for (RepositorySource src : sources.getEnabled()) {
            var cache = PluginManagerPaths.cacheDir().resolve(src.getName());
            repositories.add(RepositoryFactory.create(src, cache, http));
        }
        rebuildChecker();
    }

    public synchronized void setAllowBeta(boolean allowBeta) {
        this.allowBeta = allowBeta;
        rebuildChecker();
    }

    private void rebuildChecker() {
        Set<PluginVersion.Channel> channels = allowBeta
            ? EnumSet.of(PluginVersion.Channel.STABLE, PluginVersion.Channel.BETA)
            : EnumSet.of(PluginVersion.Channel.STABLE);
        if (updateChecker != null) updateChecker.shutdown();
        this.resolver = new CompatibilityResolver(ghidraVersion, channels);
        this.updateChecker = new UpdateChecker(repositories, installed, resolver);
    }

    public CompletableFuture<List<UpdateChecker.AvailableUpdate>> checkForUpdates() {
        return updateChecker.checkAsync();
    }

    public PluginInstaller getInstaller()   { return installer; }
    public InstalledRegistry getInstalled() { return installed; }
    public List<Repository> getRepositories() { return repositories; }
    public CompatibilityResolver getResolver() { return resolver; }

    /**
     * Reads the raw source list (including disabled entries) so the UI can
     * show everything the user has configured, not just what's currently active.
     */
    public java.util.List<RepositorySource> readAllSources() throws IOException {
        return SourcesConfig.load(PluginManagerPaths.sourcesFile()).getRepositories();
    }

    public void dispose() {
        if (updateChecker != null) updateChecker.shutdown();
    }
}
