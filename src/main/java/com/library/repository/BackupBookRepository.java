package com.library.repository;

import com.library.model.Book;
import com.library.util.AuditLogger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class BackupBookRepository implements BookRepository {
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private final Path sourceFile;
    private final int maxBackups;
    private final BookRepository delegate;

    public BackupBookRepository(String sourceFileName, int maxBackups, BookRepository delegate) {
        this.sourceFile = Path.of(sourceFileName);
        this.maxBackups = Math.max(1, maxBackups);
        this.delegate = delegate;
    }

    @Override
    public Map<Integer, Book> loadAll() {
        return delegate.loadAll();
    }

    @Override
    public void saveAll(Collection<Book> books) {
        createBackupIfPresent();
        delegate.saveAll(books);
        pruneOldBackups();
    }

    private void createBackupIfPresent() {
        if (!Files.exists(sourceFile)) return;

        String backupName = sourceFile.getFileName().toString() + ".bak-" + TS_FORMAT.format(LocalDateTime.now());
        Path backupPath = sourceFile.resolveSibling(backupName);

        try {
            Files.copy(sourceFile, backupPath, StandardCopyOption.REPLACE_EXISTING);
            AuditLogger.log("BOOKS_BACKUP_CREATE", "backup=" + backupPath.getFileName());
        } catch (Exception ex) {
            AuditLogger.log("BOOKS_BACKUP_FAIL", "reason=" + ex.getMessage());
        }
    }

    private void pruneOldBackups() {
        Path parent = sourceFile.getParent();
        if (parent == null) parent = Path.of(".");

        String prefix = sourceFile.getFileName().toString() + ".bak-";
        try {
            List<Path> backups = new ArrayList<>();
            try (var stream = Files.list(parent)) {
                stream.filter(p -> p.getFileName().toString().startsWith(prefix)).forEach(backups::add);
            }

            backups.sort(Comparator.comparing(Path::getFileName).reversed());
            for (int i = maxBackups; i < backups.size(); i++) {
                Files.deleteIfExists(backups.get(i));
            }
        } catch (Exception ex) {
            AuditLogger.log("BOOKS_BACKUP_PRUNE_FAIL", "reason=" + ex.getMessage());
        }
    }
}
