package pluginmanager.net;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Pairs a cached response body on disk with its ETag / Last-Modified headers,
 * so subsequent fetches can be conditional.
 */
public final class CachedResource {

    private final Path bodyFile;
    private final Path metaFile;

    public CachedResource(Path bodyFile) {
        this.bodyFile = bodyFile;
        this.metaFile = bodyFile.resolveSibling(bodyFile.getFileName() + ".meta");
    }

    public String getEtag() throws IOException {
        return readMeta("etag");
    }

    public String getLastModified() throws IOException {
        return readMeta("last-modified");
    }

    public byte[] readBody() throws IOException {
        return Files.exists(bodyFile) ? Files.readAllBytes(bodyFile) : null;
    }

    public void store(byte[] body, String etag, String lastModified) throws IOException {
        Files.createDirectories(bodyFile.getParent());
        Files.write(bodyFile, body);
        Properties p = new Properties();
        if (etag != null)         p.setProperty("etag", etag);
        if (lastModified != null) p.setProperty("last-modified", lastModified);
        try (var out = Files.newOutputStream(metaFile)) {
            p.store(out, null);
        }
    }

    private String readMeta(String key) throws IOException {
        if (!Files.exists(metaFile)) return null;
        Properties p = new Properties();
        try (var in = Files.newInputStream(metaFile)) {
            p.load(in);
        }
        return p.getProperty(key);
    }
}
