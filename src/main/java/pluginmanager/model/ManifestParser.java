package pluginmanager.model;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Parses index.json and manifest.json into model objects.
 * Unknown fields are ignored -- schema forward-compat.
 */
public final class ManifestParser {

    public static RepositoryIndex parseIndex(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        int schema = getInt(o, "schema", 1);
        String name = getString(o, "name", "");
        String updated = getString(o, "updated", "");
        List<RepositoryIndex.Entry> entries = new ArrayList<>();
        if (o.has("plugins")) {
            for (JsonElement el : o.getAsJsonArray("plugins")) {
                JsonObject e = el.getAsJsonObject();
                entries.add(new RepositoryIndex.Entry(
                    getString(e, "id", null),
                    getString(e, "latest", null),
                    getString(e, "path", null)));
            }
        }
        return new RepositoryIndex(schema, name, updated, entries);
    }

    public static PluginManifest parseManifest(String json) {
        return parseManifest(json, "");
    }

    /**
     * Parse a manifest and resolve every relative {@code artifact} URL against
     * {@code baseUrl} (typically the manifest's own URL) so downstream code
     * only ever deals with absolute artifact locations.
     */
    public static PluginManifest parseManifest(String json, String baseUrl) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        String id = getString(o, "id", null);
        String name = getString(o, "name", id);
        String description = getString(o, "description", "");
        String author = getString(o, "author", "");
        String homepage = getString(o, "homepage", "");
        String license = getString(o, "license", "");

        List<PluginVersion> versions = new ArrayList<>();
        if (o.has("versions")) {
            for (JsonElement el : o.getAsJsonArray("versions")) {
                versions.add(parseVersion(el.getAsJsonObject(), baseUrl));
            }
        } else if (o.has("version")) {
            versions.add(parseVersion(o, baseUrl));
        }
        PluginManifest m = new PluginManifest(id, name, description, author, homepage, license, versions);
        m.setBaseUrl(baseUrl);
        String readme = getString(o, "readme_url", "");
        if (!readme.isEmpty() && !baseUrl.isEmpty()) {
            readme = pluginmanager.repo.Repository.resolve(baseUrl, readme);
        }
        m.setReadmeUrl(readme);
        return m;
    }

    private static PluginVersion parseVersion(JsonObject o, String baseUrl) {
        List<PluginVersion.Dependency> deps = new ArrayList<>();
        if (o.has("dependencies")) {
            for (JsonElement el : o.getAsJsonArray("dependencies")) {
                JsonObject d = el.getAsJsonObject();
                deps.add(new PluginVersion.Dependency(
                    getString(d, "id", null),
                    getString(d, "version", "")));
            }
        }
        PluginVersion.Channel channel;
        try {
            channel = PluginVersion.Channel.valueOf(getString(o, "channel", "STABLE").toUpperCase());
        } catch (IllegalArgumentException e) {
            channel = PluginVersion.Channel.STABLE;
        }
        String artifact = getString(o, "artifact", null);
        if (artifact != null && !baseUrl.isEmpty()) {
            artifact = pluginmanager.repo.Repository.resolve(baseUrl, artifact);
        }
        return new PluginVersion(
            getString(o, "version", null),
            getString(o, "ghidra", ""),
            getString(o, "java", ""),
            artifact,
            getString(o, "sha256", ""),
            getLong(o, "size", 0),
            getString(o, "released", ""),
            channel,
            getBool(o, "yanked", false),
            getString(o, "yanked_reason", ""),
            deps);
    }

    private static String getString(JsonObject o, String k, String d) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : d;
    }
    private static int getInt(JsonObject o, String k, int d) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsInt() : d;
    }
    private static long getLong(JsonObject o, String k, long d) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsLong() : d;
    }
    private static boolean getBool(JsonObject o, String k, boolean d) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsBoolean() : d;
    }

    // silence unused warning
    @SuppressWarnings("unused")
    private static JsonArray arrayOrEmpty(JsonObject o, String k) {
        return o.has(k) ? o.getAsJsonArray(k) : new JsonArray();
    }
}
