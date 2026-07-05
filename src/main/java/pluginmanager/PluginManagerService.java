package pluginmanager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import java.nio.file.Path;
import java.nio.file.Paths;

import pluginmanager.config.RepositorySource;
import pluginmanager.config.SourcesConfig;
import pluginmanager.install.PluginInstaller;
import pluginmanager.model.PluginVersion;
import pluginmanager.net.HttpFetcher;
import pluginmanager.repo.Repository;
import pluginmanager.state.InstalledRegistry;
import pluginmanager.update.UpdateChecker;
import pluginmanager.version.CompatibilityResolver;

/**
 * Composition root -- the plugin instantiates this once and hands it to UI
 * components.
 */
public class PluginManagerService {

    private final List<Repository> repositories;
    private final InstalledRegistry installed;
    private final CompatibilityResolver resolver;
    private final UpdateChecker updateChecker;
    private final PluginInstaller installer;

    public PluginManagerService(String ghidraVersion) throws IOException {
        SourcesConfig sources = SourcesConfig.load(PluginManagerPaths.sourcesFile());
        HttpFetcher http = new HttpFetcher(5000, 15000);

        this.repositories = new ArrayList<>();
        for (RepositorySource src : sources.getEnabled()) {
            var cache = PluginManagerPaths.cacheDir().resolve(src.getName());
            repositories.add(new Repository(src, cache, http));
        }

        this.installed = new InstalledRegistry(PluginManagerPaths.installedFile());
        this.installed.load();

        Set<PluginVersion.Channel> channels = EnumSet.of(PluginVersion.Channel.STABLE);
        this.resolver = new CompatibilityResolver(ghidraVersion, channels);
        this.updateChecker = new UpdateChecker(repositories, installed, resolver);

        Path extensionsDir = Paths.get(System.getProperty("user.home"),
            ".ghidra", "extensions");
        Path downloads = PluginManagerPaths.root().resolve("downloads");
        this.installer = new PluginInstaller(http, extensionsDir, downloads, installed);
    }

    public PluginInstaller getInstaller() { return installer; }

    public CompletableFuture<List<UpdateChecker.AvailableUpdate>> checkForUpdates() {
        return updateChecker.checkAsync();
    }

    public InstalledRegistry getInstalled() { return installed; }
    public List<Repository> getRepositories() { return repositories; }
    public CompatibilityResolver getResolver() { return resolver; }

    public void dispose() {
        updateChecker.shutdown();
    }
}
