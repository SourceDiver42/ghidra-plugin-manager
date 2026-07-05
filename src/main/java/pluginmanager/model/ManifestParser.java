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
                versions.add(parseVersion(el.getAsJsonObject()));
            }
        } else if (o.has("version")) {
            // sidecar shape (single version at the root)
            versions.add(parseVersion(o));
        }
        return new PluginManifest(id, name, description, author, homepage, license, versions);
    }

    private static PluginVersion parseVersion(JsonObject o) {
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
        return new PluginVersion(
            getString(o, "version", null),
            getString(o, "ghidra", ""),
            getString(o, "java", ""),
            getString(o, "artifact", null),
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
