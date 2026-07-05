package pluginmanager.state;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Persists which plugin versions we installed and where they came from.
 * Ghidra tracks extensions itself, but that state doesn't know about repos
 * or which channel a version came from -- this file fills that gap.
 */
public class InstalledRegistry {

    private final Path file;
    private final Map<String, InstalledPlugin> byId = new LinkedHashMap<>();

    public InstalledRegistry(Path file) {
        this.file = file;
    }

    public void load() throws IOException {
        byId.clear();
        if (!Files.exists(file)) return;
        JsonArray arr = JsonParser.parseString(Files.readString(file)).getAsJsonArray();
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            InstalledPlugin ip = new InstalledPlugin(
                o.get("id").getAsString(),
                o.get("version").getAsString(),
                o.has("repo") ? o.get("repo").getAsString() : "",
                o.has("installed_at") ? o.get("installed_at").getAsString() : "");
            byId.put(ip.getId(), ip);
        }
    }

    public void save() throws IOException {
        JsonArray arr = new JsonArray();
        for (InstalledPlugin ip : byId.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", ip.getId());
            o.addProperty("version", ip.getVersion());
            o.addProperty("repo", ip.getRepo());
            o.addProperty("installed_at", ip.getInstalledAt());
            arr.add(o);
        }
        Files.createDirectories(file.getParent());
        Files.writeString(file, arr.toString());
    }

    public InstalledPlugin get(String id) { return byId.get(id); }
    public Map<String, InstalledPlugin> all() { return byId; }

    public void put(InstalledPlugin ip) { byId.put(ip.getId(), ip); }
    public void remove(String id) { byId.remove(id); }
}
