package pluginmanager.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Loads sources.yaml from the user config dir.
 *
 * Format (kept trivial for now -- no full YAML dep):
 *   # comment
 *   name=official url=https://... type=static enabled=true
 *   name=my-org  url=https://... type=github
 */
public class SourcesConfig {

    private final List<RepositorySource> repositories;

    private SourcesConfig(List<RepositorySource> repos) {
        this.repositories = Collections.unmodifiableList(repos);
    }

    public List<RepositorySource> getRepositories() {
        return repositories;
    }

    public List<RepositorySource> getEnabled() {
        List<RepositorySource> out = new ArrayList<>();
        for (RepositorySource r : repositories) {
            if (r.isEnabled()) out.add(r);
        }
        return out;
    }

    public static SourcesConfig load(Path file) throws IOException {
        if (!Files.exists(file)) {
            return new SourcesConfig(new ArrayList<>());
        }
        List<RepositorySource> repos = new ArrayList<>();
        for (String raw : Files.readAllLines(file)) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            repos.add(parseLine(line));
        }
        return new SourcesConfig(repos);
    }

    private static RepositorySource parseLine(String line) {
        String name = null, url = null;
        RepositorySource.Type type = RepositorySource.Type.STATIC;
        boolean enabled = true;
        for (String tok : line.split("\\s+")) {
            int eq = tok.indexOf('=');
            if (eq < 0) continue;
            String k = tok.substring(0, eq);
            String v = tok.substring(eq + 1);
            switch (k) {
                case "name":    name = v; break;
                case "url":     url = v; break;
                case "type":    type = RepositorySource.Type.valueOf(v.toUpperCase()); break;
                case "enabled": enabled = Boolean.parseBoolean(v); break;
            }
        }
        if (name == null || url == null) {
            throw new IllegalArgumentException("sources.yaml entry missing name or url: " + line);
        }
        return new RepositorySource(name, url, type, enabled);
    }
}
