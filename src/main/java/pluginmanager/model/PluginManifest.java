package pluginmanager.model;

import java.util.Collections;
import java.util.List;

/**
 * A plugin's full manifest -- all known versions, newest first.
 */
public class PluginManifest {

    private final String id;
    private final String name;
    private final String description;
    private final String author;
    private final String homepage;
    private final String license;
    private final List<PluginVersion> versions;
    private String baseUrl = "";
    private String readmeUrl = "";

    public PluginManifest(String id, String name, String description, String author,
                          String homepage, String license, List<PluginVersion> versions) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.author = author;
        this.homepage = homepage;
        this.license = license;
        this.versions = Collections.unmodifiableList(versions);
    }

    /** URL the manifest was loaded from -- used to resolve relative artifact paths. */
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl == null ? "" : baseUrl; }

    public String getReadmeUrl() { return readmeUrl; }
    public void setReadmeUrl(String u) { this.readmeUrl = u == null ? "" : u; }

    public String getId()          { return id; }
    public String getName()        { return name; }
    public String getDescription() { return description; }
    public String getAuthor()      { return author; }
    public String getHomepage()    { return homepage; }
    public String getLicense()     { return license; }
    public List<PluginVersion> getVersions() { return versions; }
}
