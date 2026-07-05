package pluginmanager.model;

import java.util.Collections;
import java.util.List;

/**
 * Top-level repo index -- small, cheap to poll.
 */
public class RepositoryIndex {

    private final int schema;
    private final String name;
    private final String updated;
    private final List<Entry> plugins;

    public RepositoryIndex(int schema, String name, String updated, List<Entry> plugins) {
        this.schema = schema;
        this.name = name;
        this.updated = updated;
        this.plugins = Collections.unmodifiableList(plugins);
    }

    public int getSchema()          { return schema; }
    public String getName()         { return name; }
    public String getUpdated()      { return updated; }
    public List<Entry> getPlugins() { return plugins; }

    public static class Entry {
        private final String id;
        private final String latest;
        private final String path;   // relative to repo base OR absolute URL

        public Entry(String id, String latest, String path) {
            this.id = id;
            this.latest = latest;
            this.path = path;
        }
        public String getId()     { return id; }
        public String getLatest() { return latest; }
        public String getPath()   { return path; }
    }
}
