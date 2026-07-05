package pluginmanager.ui;

import pluginmanager.model.PluginManifest;
import pluginmanager.model.PluginVersion;
import pluginmanager.repo.Repository;

/**
 * One row in the plugin browser: what the repo offers plus whatever we
 * currently have installed.
 */
public class PluginRow {

    public enum Status { NOT_INSTALLED, UP_TO_DATE, UPDATE_AVAILABLE, INCOMPATIBLE }

    private final Repository repository;
    private final PluginManifest manifest;
    private final PluginVersion bestCompatible;   // null if none
    private final String installedVersion;        // null if not installed
    private final Status status;

    public PluginRow(Repository repository, PluginManifest manifest,
                     PluginVersion bestCompatible, String installedVersion, Status status) {
        this.repository = repository;
        this.manifest = manifest;
        this.bestCompatible = bestCompatible;
        this.installedVersion = installedVersion;
        this.status = status;
    }

    public Repository getRepository()     { return repository; }
    public PluginManifest getManifest()   { return manifest; }
    public PluginVersion getBest()        { return bestCompatible; }
    public String getInstalledVersion()   { return installedVersion; }
    public Status getStatus()             { return status; }
}
