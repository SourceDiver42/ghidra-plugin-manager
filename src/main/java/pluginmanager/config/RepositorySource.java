package pluginmanager.config;

/**
 * A repository the user has subscribed to. Loaded from sources.yaml.
 */
public class RepositorySource {

    public enum Type {
        STATIC,   // plain http(s) index.json
        GITHUB    // virtual repo backed by GitHub releases
    }

    private final String name;
    private final String url;
    private final Type type;
    private final boolean enabled;

    public RepositorySource(String name, String url, Type type, boolean enabled) {
        this.name = name;
        this.url = url;
        this.type = type;
        this.enabled = enabled;
    }

    public String getName() { return name; }
    public String getUrl() { return url; }
    public Type getType() { return type; }
    public boolean isEnabled() { return enabled; }
}
