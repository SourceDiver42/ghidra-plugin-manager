package pluginmanager.install;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;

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

    public PluginInstaller(HttpFetcher http, Path extensionsDir, Path downloadDir,
                           InstalledRegistry registry) {
        this.http = http;
        this.extensionsDir = extensionsDir;
        this.downloadDir = downloadDir;
        this.registry = registry;
    }

    public void install(Repository repo, PluginManifest manifest, PluginVersion version)
            throws IOException, NoSuchAlgorithmException {
        if (version.isYanked()) {
            throw new IOException("refusing to install yanked version " + version.getVersion()
                + (version.getYankedReason().isEmpty() ? "" : ": " + version.getYankedReason()));
        }

        String artifactUrl = Repository.resolve(repo.getSource().getUrl(), version.getArtifact());
        Path tmp = downloadDir.resolve(manifest.getId() + "-" + version.getVersion() + ".zip");
        http.downloadTo(artifactUrl, tmp);

        if (!version.getSha256().isEmpty()) {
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
