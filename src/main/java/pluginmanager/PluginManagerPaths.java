package pluginmanager;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Well-known locations for config, cache and state.
 */
public final class PluginManagerPaths {

    private PluginManagerPaths() {}

    public static Path root() {
        String home = System.getProperty("user.home");
        return Paths.get(home, ".ghidra", "plugin-manager");
    }

    public static Path sourcesFile() { return root().resolve("sources.list"); }
    public static Path installedFile() { return root().resolve("installed.json"); }
    public static Path cacheDir() { return root().resolve("cache"); }
}
