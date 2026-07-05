package pluginmanager.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Appends new repositories to sources.list. Format matches SourcesConfig.
 */
public final class SourcesWriter {

    private SourcesWriter() {}

    public static void writeAll(Path file, java.util.List<RepositorySource> repos) throws IOException {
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

    public static void append(Path file, RepositorySource repo) throws IOException {
        Files.createDirectories(file.getParent());
        String line = String.format(
            "name=%s url=%s type=%s enabled=%s%n",
            repo.getName(), repo.getUrl(),
            repo.getType().name().toLowerCase(),
            repo.isEnabled());
        if (!Files.exists(file)) {
            Files.writeString(file, line);
        } else {
            Files.writeString(file, line, StandardOpenOption.APPEND);
        }
    }
}
