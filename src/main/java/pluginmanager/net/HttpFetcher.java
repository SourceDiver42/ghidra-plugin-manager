package pluginmanager.net;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Small HTTP GET with ETag-based conditional fetches. No third-party deps --
 * Ghidra ships with a bundled HTTP stack we could swap in later.
 */
public final class HttpFetcher {

    public static final class Result {
        public final int status;
        public final byte[] body;      // null on 304
        public final String etag;
        public final String lastModified;
        public Result(int status, byte[] body, String etag, String lastModified) {
            this.status = status;
            this.body = body;
            this.etag = etag;
            this.lastModified = lastModified;
        }
    }

    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    public HttpFetcher(int connectTimeoutMs, int readTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
        this.readTimeoutMs = readTimeoutMs;
    }

    public Result fetch(String url, String priorEtag, String priorLastModified) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(connectTimeoutMs);
        conn.setReadTimeout(readTimeoutMs);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("Accept", "application/json, */*");
        conn.setRequestProperty("User-Agent", "ghidra-plugin-manager/0.1");
        if (priorEtag != null && !priorEtag.isEmpty()) {
            conn.setRequestProperty("If-None-Match", priorEtag);
        }
        if (priorLastModified != null && !priorLastModified.isEmpty()) {
            conn.setRequestProperty("If-Modified-Since", priorLastModified);
        }

        int status = conn.getResponseCode();
        String etag = conn.getHeaderField("ETag");
        String lastMod = conn.getHeaderField("Last-Modified");

        if (status == HttpURLConnection.HTTP_NOT_MODIFIED) {
            return new Result(status, null, etag, lastMod);
        }
        if (status >= 400) {
            throw new IOException("HTTP " + status + " for " + url);
        }

        byte[] body = conn.getInputStream().readAllBytes();
        return new Result(status, body, etag, lastMod);
    }

    public void downloadTo(String url, Path dest) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(connectTimeoutMs);
        conn.setReadTimeout(readTimeoutMs);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", "ghidra-plugin-manager/0.1");
        try (var in = conn.getInputStream()) {
            Files.createDirectories(dest.getParent());
            Files.copy(in, dest);
        }
    }

    public static String utf8(byte[] b) {
        return new String(b, StandardCharsets.UTF_8);
    }
}
