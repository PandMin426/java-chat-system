package com.chatapp.common.config;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Properties;

/**
 * Reads the {@code config.properties} shared by user.jar, admin.jar and server.jar. Lookup order:
 * {@code -Dchat.config=<file>}, then the file next to the running jar, then the working directory.
 * No file found means an empty config: every getter returns its default.
 */
public final class AppConfig {

    public static final String FILE_NAME = "config.properties";

    private final Properties props;
    private final Path source;

    private AppConfig(Properties props, Path source) {
        this.props = props;
        this.source = source;
    }

    public static AppConfig load() {
        return load(System.getProperty("chat.config"), jarDir(), Path.of("").toAbsolutePath());
    }

    static AppConfig load(String explicitPath, Path jarDir, Path workDir) {
        if (explicitPath != null && !explicitPath.isBlank()) {
            Path file = Path.of(explicitPath);
            if (!Files.isRegularFile(file)) {
                throw new IllegalStateException("Config file not found: " + file.toAbsolutePath());
            }
            return read(file);
        }
        for (Path dir : new Path[] {jarDir, workDir}) {
            if (dir != null && Files.isRegularFile(dir.resolve(FILE_NAME))) {
                return read(dir.resolve(FILE_NAME));
            }
        }
        return new AppConfig(new Properties(), null);
    }

    /** The file that was read, or {@code null} when no config file was found. */
    public Path source() {
        return source;
    }

    public String get(String key, String defaultValue) {
        String value = props.getProperty(key);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    public int getInt(String key, int defaultValue) {
        String value = get(key, null);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number for " + key + ": " + value, e);
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key, null);
        return value == null ? defaultValue : Boolean.parseBoolean(value);
    }

    private static AppConfig read(Path file) {
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file.toAbsolutePath(), e);
        }
        return new AppConfig(props, file.toAbsolutePath());
    }

    /** Folder of the running jar; {@code null} when running from classes (IDE, tests). */
    private static Path jarDir() {
        try {
            CodeSource code = AppConfig.class.getProtectionDomain().getCodeSource();
            if (code == null) {
                return null;
            }
            Path location = Path.of(code.getLocation().toURI());
            return Files.isRegularFile(location) ? location.getParent() : null;
        } catch (URISyntaxException | SecurityException e) {
            return null;
        }
    }
}
