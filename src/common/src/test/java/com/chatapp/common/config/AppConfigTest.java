package com.chatapp.common.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    @TempDir
    Path tmp;

    private Path write(String dir, String content) throws IOException {
        Path folder = Files.createDirectories(tmp.resolve(dir));
        return Files.writeString(folder.resolve(AppConfig.FILE_NAME), content);
    }

    @Test
    void explicitPathWinsOverJarAndWorkingDir() throws IOException {
        Path explicit = write("explicit", "chat.port=7000\n");
        Path jar = write("jar", "chat.port=8000\n").getParent();
        Path work = write("work", "chat.port=9000\n").getParent();

        AppConfig config = AppConfig.load(explicit.toString(), jar, work);

        assertEquals(7000, config.getInt("chat.port", 9999));
        assertEquals(explicit.toAbsolutePath(), config.source());
    }

    @Test
    void jarDirWinsOverWorkingDir() throws IOException {
        Path jar = write("jar", "chat.host=jar-host\n").getParent();
        Path work = write("work", "chat.host=work-host\n").getParent();

        assertEquals("jar-host", AppConfig.load(null, jar, work).get("chat.host", "localhost"));
    }

    @Test
    void readsWorkingDirAndTrimsValues() throws IOException {
        Path work = write("work", "chat.mock = true \nchat.host=  tên-máy  \n").getParent();

        AppConfig config = AppConfig.load(null, null, work);

        assertTrue(config.getBoolean("chat.mock", false));
        assertEquals("tên-máy", config.get("chat.host", "localhost"));
    }

    @Test
    void noFileMeansDefaults() {
        AppConfig config = AppConfig.load(null, null, tmp);

        assertNull(config.source());
        assertEquals("localhost", config.get("chat.host", "localhost"));
        assertEquals(9999, config.getInt("chat.port", 9999));
        assertFalse(config.getBoolean("chat.mock", false));
    }

    @Test
    void missingExplicitFileFails() {
        String missing = tmp.resolve("nope.properties").toString();

        assertThrows(IllegalStateException.class, () -> AppConfig.load(missing, null, tmp));
    }

    @Test
    void badNumberNamesTheKey() throws IOException {
        Path work = write("work", "chat.port=abc\n").getParent();
        AppConfig config = AppConfig.load(null, null, work);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> config.getInt("chat.port", 9999));
        assertTrue(e.getMessage().contains("chat.port"));
    }
}
