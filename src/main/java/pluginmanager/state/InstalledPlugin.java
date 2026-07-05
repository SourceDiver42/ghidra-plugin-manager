package pluginmanager.state;

public class InstalledPlugin {

    private final String id;
    private final String version;
    private final String repo;
    private final String installedAt;

    public InstalledPlugin(String id, String version, String repo, String installedAt) {
        this.id = id;
        this.version = version;
        this.repo = repo;
        this.installedAt = installedAt;
    }

    public String getId()          { return id; }
    public String getVersion()     { return version; }
    public String getRepo()        { return repo; }
    public String getInstalledAt() { return installedAt; }
}
