package pluginmanager.install;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import pluginmanager.model.PluginManifest;
import pluginmanager.model.PluginVersion;
import pluginmanager.net.HttpFetcher;
import pluginmanager.repo.Repository;
import pluginmanager.state.InstalledPlugin;
import pluginmanager.state.InstalledRegistry;

/**
 * Downloads a plugin zip, verifies its checksum, and drops it in the user's
 * Ghidra extensions directory. Ghidra picks up the zip on the next restart.
 */
public class PluginInstaller {

    private final HttpFetcher http;
    private final Path extensionsDir;
    private final Path downloadDir;
    private final InstalledRegistry registry;
    private volatile boolean verifySha = true;

    public PluginInstaller(HttpFetcher http, Path extensionsDir, Path downloadDir,
                           InstalledRegistry registry) {
        this.http = http;
        this.extensionsDir = extensionsDir;
        this.downloadDir = downloadDir;
        this.registry = registry;
    }

    public void setVerifySha(boolean verifySha) { this.verifySha = verifySha; }
    public boolean isVerifySha() { return verifySha; }

    public void install(Repository repo, PluginManifest manifest, PluginVersion version)
            throws IOException, NoSuchAlgorithmException {
        if (version.isYanked()) {
            throw new IOException("refusing to install yanked version " + version.getVersion()
                + (version.getYankedReason().isEmpty() ? "" : ": " + version.getYankedReason()));
        }

        String artifactUrl = Repository.resolve(manifest.getBaseUrl(), version.getArtifact());
        Path tmp = downloadDir.resolve(manifest.getId() + "-" + version.getVersion() + ".zip");
        http.downloadTo(artifactUrl, tmp);

        if (verifySha && !version.getSha256().isEmpty()) {
            String actual = sha256(tmp);
            if (!actual.equalsIgnoreCase(version.getSha256())) {
                Files.deleteIfExists(tmp);
                throw new IOException("sha256 mismatch for " + manifest.getId()
                    + ": expected " + version.getSha256() + " got " + actual);
            }
        }

        Files.createDirectories(extensionsDir);
        Path dest = extensionsDir.resolve(tmp.getFileName());
        Files.move(tmp, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        registry.put(new InstalledPlugin(
            manifest.getId(), version.getVersion(),
            repo.getSource().getName(), Instant.now().toString()));
        registry.save();
    }

    /**
     * Removes the plugin's zip from the extensions dir and any extracted copy
     * Ghidra unpacked under a user settings dir. Ghidra needs a restart before
     * the change becomes visible in the running tool.
     */
    public UninstallResult uninstall(String pluginId) throws IOException {
        var installed = registry.get(pluginId);
        if (installed == null) {
            throw new IOException("not installed: " + pluginId);
        }

        List<Path> removed = new ArrayList<>();
        Path zip = extensionsDir.resolve(pluginId + "-" + installed.getVersion() + ".zip");
        if (Files.deleteIfExists(zip)) removed.add(zip);

        removed.addAll(removeExtractedCopies(pluginId));

        registry.remove(pluginId);
        registry.save();
        return new UninstallResult(removed);
    }

    /**
     * Ghidra extracts each installed extension into
     * {@code ~/.ghidra/.ghidra_<VERSION>_<edition>/Extensions/<name>/}. Match by
     * plugin id -- if the extension.properties `name` differs, users may need to
     * clean up manually.
     */
    private List<Path> removeExtractedCopies(String pluginId) {
        List<Path> removed = new ArrayList<>();
        Path home = Path.of(System.getProperty("user.home"), ".ghidra");
        if (!Files.isDirectory(home)) return removed;
        try (var dirs = Files.list(home)) {
            dirs.filter(Files::isDirectory)
                .filter(p -> p.getFileName().toString().startsWith(".ghidra_"))
                .map(p -> p.resolve("Extensions").resolve(pluginId))
                .filter(Files::isDirectory)
                .forEach(p -> {
                    try { deleteRecursively(p); removed.add(p); }
                    catch (IOException e) { /* best effort */ }
                });
        } catch (IOException ignored) {
        }
        return removed;
    }

    private static void deleteRecursively(Path root) throws IOException {
        try (var stream = Files.walk(root)) {
            stream.sorted(java.util.Comparator.reverseOrder())
                  .forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) {} });
        }
    }

    public static class UninstallResult {
        public final List<Path> removed;
        public UninstallResult(List<Path> removed) { this.removed = removed; }
    }

    private static String sha256(Path file) throws IOException, NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (var in = Files.newInputStream(file)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
