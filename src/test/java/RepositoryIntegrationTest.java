import com.library.model.Book;
import com.library.repository.BackupBookRepository;
import com.library.repository.BookRepository;
import com.library.repository.FileBookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepositoryIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void saveThenReloadKeepsDataAndWritesVersionHeader() throws Exception {
        Path file = tempDir.resolve("books-it.txt");
        BookRepository repo = new FileBookRepository(file.toString());
        repo.saveAll(List.of(new Book(1, "Clean Architecture", "Robert Martin")));

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertTrue(lines.get(0).startsWith("#LIBRARY_BOOKS_V1"));

        Map<Integer, Book> loaded = repo.loadAll();
        assertEquals(1, loaded.size());
        assertEquals("Clean Architecture", loaded.get(1).getTitle());
    }

    @Test
    void loadSkipsMalformedRecordAndKeepsValidOnes() throws Exception {
        Path file = tempDir.resolve("books-bad.txt");
        String valid = new Book(1, "Effective Java", "Joshua Bloch").toFileString();
        List<String> content = List.of(
                "#LIBRARY_BOOKS_V1",
                valid,
                "malformed\tline");
        Files.write(file, content, StandardCharsets.UTF_8);

        BookRepository repo = new FileBookRepository(file.toString());
        Map<Integer, Book> loaded = repo.loadAll();

        assertEquals(1, loaded.size());
        assertEquals("Effective Java", loaded.get(1).getTitle());
    }

    @Test
    void backupRepositoryCreatesAndPrunesBackups() throws Exception {
        Path file = tempDir.resolve("books-backup.txt");
        BookRepository fileRepo = new FileBookRepository(file.toString());
        fileRepo.saveAll(List.of(new Book(1, "Book A", "Author A")));

        BookRepository repo = new BackupBookRepository(file.toString(), 1, fileRepo);

        repo.saveAll(List.of(new Book(1, "Book A", "Author A"), new Book(2, "Book B", "Author B")));
        Thread.sleep(1100);
        repo.saveAll(List.of(new Book(1, "Book A", "Author A"), new Book(2, "Book B", "Author B"), new Book(3, "Book C", "Author C")));

        try (var stream = Files.list(tempDir)) {
            long backups = stream.filter(p -> p.getFileName().toString().startsWith("books-backup.txt.bak-")).count();
            assertEquals(1, backups);
        }
    }
}
