package pluginmanager.model;

import java.util.Collections;
import java.util.List;

/**
 * A single version entry inside a plugin manifest.
 */
public class PluginVersion {

    public enum Channel { STABLE, BETA, DEV }

    private final String version;
    private final String ghidraRange;   // e.g. ">=11.2,<12.0"
    private final String javaRange;
    private final String artifact;      // relative or absolute URL
    private final String sha256;
    private final long size;
    private final String released;
    private final Channel channel;
    private final boolean yanked;
    private final String yankedReason;
    private final List<Dependency> dependencies;

    public PluginVersion(String version, String ghidraRange, String javaRange,
                         String artifact, String sha256, long size, String released,
                         Channel channel, boolean yanked, String yankedReason,
                         List<Dependency> dependencies) {
        this.version = version;
        this.ghidraRange = ghidraRange;
        this.javaRange = javaRange;
        this.artifact = artifact;
        this.sha256 = sha256;
        this.size = size;
        this.released = released;
        this.channel = channel;
        this.yanked = yanked;
        this.yankedReason = yankedReason;
        this.dependencies = dependencies == null
            ? Collections.emptyList()
            : Collections.unmodifiableList(dependencies);
    }

    public String getVersion()           { return version; }
    public String getGhidraRange()       { return ghidraRange; }
    public String getJavaRange()         { return javaRange; }
    public String getArtifact()          { return artifact; }
    public String getSha256()            { return sha256; }
    public long   getSize()              { return size; }
    public String getReleased()          { return released; }
    public Channel getChannel()          { return channel; }
    public boolean isYanked()            { return yanked; }
    public String getYankedReason()      { return yankedReason; }
    public List<Dependency> getDependencies() { return dependencies; }

    public static class Dependency {
        private final String id;
        private final String versionRange;
        public Dependency(String id, String versionRange) {
            this.id = id;
            this.versionRange = versionRange;
        }
        public String getId() { return id; }
        public String getVersionRange() { return versionRange; }
    }
}
