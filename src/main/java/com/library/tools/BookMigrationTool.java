package com.library.tools;

import com.library.model.Book;
import com.library.repository.BackupBookRepository;
import com.library.repository.BookRepository;
import com.library.repository.FileBookRepository;
import com.library.repository.SqliteBookRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BookMigrationTool {

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            printUsage();
            return;
        }

        String source = args[0].trim();
        String target = args.length == 2 ? args[1].trim() : source;
        if (source.isEmpty() || target.isEmpty()) {
            printUsage();
            return;
        }

        if (isFileSpec(source)) {
            Path sourcePath = Path.of(source);
            if (!Files.exists(sourcePath)) {
                System.out.println("Source file not found: " + source);
                return;
            }
        }

        try {
            BookRepository sourceRepo = buildRepositoryForRead(source);
            Map<Integer, Book> loaded = sourceRepo.loadAll();
            List<Book> books = new ArrayList<>(loaded.values());

            BookRepository targetRepo = buildRepositoryForWrite(source, target);

            targetRepo.saveAll(books);

            System.out.println("Migration complete.");
            System.out.println("Source: " + source);
            System.out.println("Target: " + target);
            System.out.println("Books migrated: " + books.size());
            if (source.equals(target) && isFileSpec(target)) {
                System.out.println("Backup policy: enabled (keeps up to 10 backups)");
            }
            if (isSqliteSpec(target)) {
                System.out.println("Target storage: SQLite");
            } else {
                System.out.println("Target file format: #LIBRARY_BOOKS_V1 + tab-delimited records");
            }
        } catch (Exception ex) {
            System.out.println("Migration failed: " + ex.getMessage());
        }
    }

    private static boolean isSqliteSpec(String spec) {
        return spec.toLowerCase().startsWith("sqlite:");
    }

    private static boolean isFileSpec(String spec) {
        return !isSqliteSpec(spec);
    }

    private static String sqlitePath(String spec) {
        String path = spec.substring("sqlite:".length()).trim();
        return path.isEmpty() ? "library.db" : path;
    }

    private static BookRepository buildRepositoryForRead(String spec) {
        if (isSqliteSpec(spec)) {
            return new SqliteBookRepository(sqlitePath(spec));
        }
        return new FileBookRepository(spec);
    }

    private static BookRepository buildRepositoryForWrite(String source, String target) {
        if (isSqliteSpec(target)) {
            return new SqliteBookRepository(sqlitePath(target));
        }

        if (source.equals(target)) {
            return new BackupBookRepository(target, 10, new FileBookRepository(target));
        }

        return new FileBookRepository(target);
    }

    private static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java com.library.tools.BookMigrationTool <sourceFile> [targetFile]");
        System.out.println("Examples:");
        System.out.println("  java com.library.tools.BookMigrationTool books.txt");
        System.out.println("  java com.library.tools.BookMigrationTool legacy-books.txt books.txt");
        System.out.println("  java com.library.tools.BookMigrationTool books.txt sqlite:library.db");
        System.out.println("  java com.library.tools.BookMigrationTool sqlite:library.db books.txt");
    }
}
