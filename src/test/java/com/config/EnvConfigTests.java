package com.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class EnvConfigTests {

    private static final String LOCAL_ONLY = "ENV_CONFIG_TEST_LOCAL";
    private static final String SECRET_ONLY = "ENV_CONFIG_TEST_SECRET";
    private static final String IN_BOTH = "ENV_CONFIG_TEST_BOTH";

    @TempDir
    private Path local;

    @TempDir
    private Path secrets;

    @AfterEach
    void forgetLoadedSettings() {
        System.clearProperty(LOCAL_ONLY);
        System.clearProperty(SECRET_ONLY);
        System.clearProperty(IN_BOTH);
    }

    @Test
    void readsTheSettingsFileOfEveryDirectory() throws IOException {
        write(local, LOCAL_ONLY + "=from-local");
        write(secrets, SECRET_ONLY + "=from-secrets");

        EnvConfig.load(local, secrets);

        assertThat(System.getProperty(LOCAL_ONLY)).isEqualTo("from-local");
        assertThat(System.getProperty(SECRET_ONLY)).isEqualTo("from-secrets");
    }

    @Test
    void prefersTheEarlierDirectory() throws IOException {
        write(local, IN_BOTH + "=from-local");
        write(secrets, IN_BOTH + "=from-secrets");

        EnvConfig.load(local, secrets);

        assertThat(System.getProperty(IN_BOTH)).isEqualTo("from-local");
    }

    @Test
    void leavesEnvironmentVariablesInCharge() throws IOException {
        write(secrets, "PATH=from-secrets");

        EnvConfig.load(secrets);

        assertThat(System.getProperty("PATH")).isNull();
    }

    @Test
    void ignoresADirectoryThatIsMissing() {
        EnvConfig.load(local.resolve("absent"));

        assertThat(System.getProperty(LOCAL_ONLY)).isNull();
    }

    private void write(Path directory, String line) throws IOException {
        Files.writeString(directory.resolve(".env"), line);
    }
}
