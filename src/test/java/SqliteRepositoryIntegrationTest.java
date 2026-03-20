import com.library.model.Book;
import com.library.repository.SqliteBookRepository;
import com.library.security.AuthService;
import com.library.security.Session;
import com.library.service.LibraryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteRepositoryIntegrationTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void clearProps() {
        System.clearProperty("library.repo.type");
        System.clearProperty("library.sqlite.file");
    }

    @Test
    void sqliteRepositorySaveAndLoadRoundTrip() {
        Path dbFile = tempDir.resolve("books.db");
        SqliteBookRepository repo = new SqliteBookRepository(dbFile.toString());

        Book one = new Book(1, "Clean Code", "Robert Martin");
        Book two = new Book(2, "Refactoring", "Martin Fowler", true, java.time.LocalDate.now());
        repo.saveAll(List.of(one, two));

        Map<Integer, Book> loaded = repo.loadAll();
        assertEquals(2, loaded.size());
        assertEquals("Clean Code", loaded.get(1).getTitle());
        assertTrue(loaded.get(2).isIssued());
    }

    @Test
    void libraryServiceUsesSqliteWhenConfigured() {
        Path dbFile = tempDir.resolve("library-config.db");
        System.setProperty("library.repo.type", "sqlite");
        System.setProperty("library.sqlite.file", dbFile.toString());

        LibraryService serviceA = new LibraryService();
        Session admin = new Session("admin", AuthService.Role.ADMIN);
        Session student = new Session("student1", AuthService.Role.STUDENT);

        serviceA.addBook(admin, "DDD", "Eric Evans");
        assertTrue(serviceA.issueBook(student, 1));

        LibraryService serviceB = new LibraryService();
        assertEquals(1, serviceB.getAllBooks().size());
        Book loaded = serviceB.getAllBooks().iterator().next();
        assertEquals("DDD", loaded.getTitle());
        assertTrue(loaded.isIssued());

        assertTrue(serviceB.returnBook(student, 1));
        assertTrue(serviceB.removeBook(admin, 1));
        assertFalse(serviceB.getAllBooks().iterator().hasNext());
    }

    @Test
    void sqliteLoadSkipsMalformedRowAndKeepsValidRows() throws Exception {
        Path dbFile = tempDir.resolve("books-malformed.db");
        SqliteBookRepository repo = new SqliteBookRepository(dbFile.toString());
        repo.saveAll(List.of(
                new Book(1, "Good Book", "Author One"),
                new Book(2, "Other Book", "Author Two")));

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("UPDATE books SET issued = 1, issue_date = NULL WHERE id = 1");
        }

        Map<Integer, Book> loaded = repo.loadAll();
        assertEquals(1, loaded.size());
        assertTrue(loaded.containsKey(2));
    }
}
