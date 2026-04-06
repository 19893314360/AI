package com.rental.system.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(String uploadDir) {

    public Path resolveUploadDir() {
        String configuredPath = uploadDir == null || uploadDir.isBlank() ? "./uploads" : uploadDir;
        return Paths.get(configuredPath).toAbsolutePath().normalize();
    }
}
