package com.config;

import io.github.cdimascio.dotenv.Dotenv;

import java.nio.file.Path;

public final class EnvConfig {

    private static final Path WORKING_DIRECTORY = Path.of(".");
    private static final Path SECRET_FILES = Path.of("/etc/secrets");

    private EnvConfig() {
    }

    public static void load() {
        load(WORKING_DIRECTORY, SECRET_FILES);
    }

    static void load(Path... directories) {
        for (Path directory : directories) {
            Dotenv.configure()
                    .directory(directory.toString())
                    .ignoreIfMissing()
                    .load()
                    .entries()
                    .forEach(entry -> {
                        if (System.getenv(entry.getKey()) == null
                                && System.getProperty(entry.getKey()) == null) {
                            System.setProperty(entry.getKey(), entry.getValue());
                        }
                    });
        }
    }
}
