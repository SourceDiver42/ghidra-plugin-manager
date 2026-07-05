package pluginmanager.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Rewrites sources.list. Format matches SourcesConfig.
 */
public final class SourcesWriter {

    private SourcesWriter() {}

    public static void writeAll(Path file, List<RepositorySource> repos) throws IOException {
        Files.createDirectories(file.getParent());
        StringBuilder sb = new StringBuilder();
        for (RepositorySource repo : repos) {
            sb.append(String.format("name=%s url=%s type=%s enabled=%s%n",
                repo.getName(), repo.getUrl(),
                repo.getType().name().toLowerCase(),
                repo.isEnabled()));
        }
        Files.writeString(file, sb.toString());
    }
}
