package com.tacticalarchetypes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads a resource from the test classpath, falling back to {@code src/main/resources} on disk. */
public final class TestResources {

    private TestResources() {
    }

    public static String load(String relativePath) throws IOException {
        try (InputStream in = TestResources.class.getResourceAsStream("/" + relativePath)) {
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        Path path = Path.of("src/main/resources", relativePath);
        if (Files.isRegularFile(path)) {
            return Files.readString(path, StandardCharsets.UTF_8);
        }
        throw new IOException("Resource not found on classpath or at " + path.toAbsolutePath() + ": " + relativePath);
    }
}
