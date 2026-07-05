package pluginmanager.ui;

import java.util.ArrayList;
import java.util.List;

import pluginmanager.PluginManagerService;
import pluginmanager.model.PluginManifest;
import pluginmanager.model.PluginVersion;
import pluginmanager.model.RepositoryIndex;
import pluginmanager.repo.Repository;
import pluginmanager.state.InstalledPlugin;
import pluginmanager.version.Semver;

/**
 * Walks every configured repo, resolves compatibility, and emits table rows.
 * Runs off the EDT -- call from a background thread.
 */
public class PluginRowBuilder {

    private final PluginManagerService service;

    public PluginRowBuilder(PluginManagerService service) {
        this.service = service;
    }

    public List<PluginRow> build() {
        List<PluginRow> out = new ArrayList<>();
        for (Repository repo : service.getRepositories()) {
            try {
                RepositoryIndex index = repo.loadIndex();
                for (RepositoryIndex.Entry entry : index.getPlugins()) {
                    try {
                        out.add(toRow(repo, repo.loadManifest(entry)));
                    } catch (Exception e) {
                        System.err.println("skip " + entry.getId() + ": " + e.getMessage());
                    }
                }
            } catch (Exception e) {
                System.err.println("skip repo " + repo.getSource().getName()
                    + ": " + e.getMessage());
            }
        }
        return out;
    }

    private PluginRow toRow(Repository repo, PluginManifest manifest) {
        PluginVersion best = service.getResolver().pickBest(manifest);
        InstalledPlugin installed = service.getInstalled().get(manifest.getId());
        String installedVer = installed == null ? null : installed.getVersion();

        PluginRow.Status status;
        if (installedVer == null) {
            status = best == null ? PluginRow.Status.INCOMPATIBLE : PluginRow.Status.NOT_INSTALLED;
        } else if (best == null) {
            status = PluginRow.Status.INCOMPATIBLE;
        } else if (Semver.parse(best.getVersion()).compareTo(Semver.parse(installedVer)) > 0) {
            status = PluginRow.Status.UPDATE_AVAILABLE;
        } else {
            status = PluginRow.Status.UP_TO_DATE;
        }
        return new PluginRow(repo, manifest, best, installedVer, status);
    }
}
