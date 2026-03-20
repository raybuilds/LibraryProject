package com.library.util;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

public class AuditLogger {
    private static final String AUDIT_FILE_PROPERTY = "library.audit.file";
    private static final String DEFAULT_AUDIT_FILE_NAME = "audit.log";

    public static void log(String action, String details) {
        String safeAction = action == null ? "UNKNOWN" : action.trim();
        String safeDetails = details == null ? "" : details.trim();
        String line = LocalDateTime.now() + " | " + safeAction + " | " + safeDetails + System.lineSeparator();

        try {
            Files.writeString(
                    resolveAuditPath(),
                    line,
                    StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception e) {
            System.err.println("Error writing audit log: " + e.getMessage());
        }
    }

    private static Path resolveAuditPath() {
        String configured = System.getProperty(AUDIT_FILE_PROPERTY, "").trim();
        if (!configured.isEmpty()) {
            return Path.of(configured);
        }
        return Path.of(DEFAULT_AUDIT_FILE_NAME);
    }
}
