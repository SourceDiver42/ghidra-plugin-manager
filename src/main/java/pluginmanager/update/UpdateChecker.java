package pluginmanager.update;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import pluginmanager.model.PluginManifest;
import pluginmanager.model.PluginVersion;
import pluginmanager.model.RepositoryIndex;
import pluginmanager.repo.Repository;
import pluginmanager.state.InstalledPlugin;
import pluginmanager.state.InstalledRegistry;
import pluginmanager.version.CompatibilityResolver;
import pluginmanager.version.Semver;

/**
 * Kicks off repository polls on a background thread so Ghidra startup
 * is never held up by network I/O. Results are delivered through the
 * returned CompletableFuture.
 */
public class UpdateChecker {

    private final List<Repository> repositories;
    private final InstalledRegistry installed;
    private final CompatibilityResolver resolver;
    private final ExecutorService pool;

    public UpdateChecker(List<Repository> repositories,
                         InstalledRegistry installed,
                         CompatibilityResolver resolver) {
        this.repositories = repositories;
        this.installed = installed;
        this.resolver = resolver;
        this.pool = Executors.newFixedThreadPool(
            Math.min(4, Math.max(1, repositories.size())),
            r -> {
                Thread t = new Thread(r, "plugin-manager-update");
                t.setDaemon(true);
                return t;
            });
    }

    public CompletableFuture<List<AvailableUpdate>> checkAsync() {
        return CompletableFuture.supplyAsync(this::checkNow, pool);
    }

    public void shutdown() {
        pool.shutdownNow();
    }

    private List<AvailableUpdate> checkNow() {
        List<AvailableUpdate> updates = new ArrayList<>();
        for (Repository repo : repositories) {
            try {
                RepositoryIndex index = repo.loadIndex();
                for (RepositoryIndex.Entry entry : index.getPlugins()) {
                    InstalledPlugin have = installed.get(entry.getId());
                    if (have == null) continue;
                    if (!isNewer(entry.getLatest(), have.getVersion())) continue;

                    PluginManifest manifest = repo.loadManifest(entry);
                    PluginVersion best = resolver.pickBest(manifest);
                    if (best == null) continue;
                    if (!isNewer(best.getVersion(), have.getVersion())) continue;

                    updates.add(new AvailableUpdate(
                        entry.getId(), have.getVersion(), best.getVersion(),
                        repo.getSource().getName()));
                }
            } catch (Exception e) {
                // one bad repo shouldn't blank the whole check
                System.err.println("update check failed for "
                    + repo.getSource().getName() + ": " + e.getMessage());
            }
        }
        return updates;
    }

    private static boolean isNewer(String candidate, String current) {
        return Semver.parse(candidate).compareTo(Semver.parse(current)) > 0;
    }

    public static class AvailableUpdate {
        public final String pluginId;
        public final String currentVersion;
        public final String availableVersion;
        public final String repoName;

        public AvailableUpdate(String pluginId, String currentVersion,
                               String availableVersion, String repoName) {
            this.pluginId = pluginId;
            this.currentVersion = currentVersion;
            this.availableVersion = availableVersion;
            this.repoName = repoName;
        }
    }
}
