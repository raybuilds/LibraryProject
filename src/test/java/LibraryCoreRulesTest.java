import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.library.model.Book;
import com.library.repository.FileBookRepository;
import com.library.security.AuthService;
import com.library.security.Session;
import com.library.service.LibraryService;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Collection;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LibraryCoreRulesTest {

    private static final Path BOOKS_FILE = Path.of("books.txt");
    private static final Path AUDIT_FILE = Path.of("audit.log");
    private LibraryService library;
    private Session admin;
    private Session student;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(BOOKS_FILE, "", StandardCharsets.UTF_8);
        Files.deleteIfExists(AUDIT_FILE);
        library = new LibraryService(new FileBookRepository(BOOKS_FILE.toString()));
        admin = new Session("admin", AuthService.Role.ADMIN);
        student = new Session("student1", AuthService.Role.STUDENT);
    }

    @Test
    void addBookRequiresAdminRole() {
        SecurityException ex = assertThrows(SecurityException.class,
                () -> library.addBook(student, "Clean Code", "Robert Martin"));
        assertEquals("Admin role required.", ex.getMessage());
    }

    @Test
    void removeBookFailsWhenIssued() {
        library.addBook(admin, "Refactoring", "Martin Fowler");
        boolean issued = library.issueBook(admin, 1);
        boolean removed = library.removeBook(admin, 1);

        assertTrue(issued);
        assertFalse(removed);
        assertEquals(1, library.getAllBooks().size());
    }

    @Test
    void returnBookClearsIssuedStatus() {
        library.addBook(admin, "DDD", "Eric Evans");
        assertTrue(library.issueBook(student, 1));
        assertTrue(library.returnBook(student, 1));

        Book book = library.getAllBooks().iterator().next();
        assertFalse(book.isIssued());
        assertNull(book.getIssueDate());
    }

    @Test
    void issueAndReturnRequireAuthenticatedSession() {
        library.addBook(admin, "Patterns", "GoF");

        SecurityException issueEx = assertThrows(SecurityException.class,
                () -> library.issueBook(null, 1));
        SecurityException returnEx = assertThrows(SecurityException.class,
                () -> library.returnBook(null, 1));

        assertEquals("Authentication required.", issueEx.getMessage());
        assertEquals("Authentication required.", returnEx.getMessage());
    }

    @Test
    void statusIsSafeWhenIssuedDateIsMissing() {
        Book badDataBook = new Book(99, "Broken", "Data", true, null);
        assertEquals("Issued (date unknown)", badDataBook.getStatus());
    }

    @Test
    void addBookRollsBackWhenPersistenceFails() {
        LibraryService failingLibrary = new LibraryService(new FailingRepository());

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> failingLibrary.addBook(admin, "Clean Architecture", "Robert Martin"));

        assertEquals("Simulated save failure", ex.getMessage());
        assertEquals(0, failingLibrary.getAllBooks().size());
    }

    @Test
    void issueBookRollsBackWhenPersistenceFails() {
        FailingRepository repo = new FailingRepository(Map.of(1, new Book(1, "Patterns", "GoF")));
        LibraryService failingLibrary = new LibraryService(repo);

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> failingLibrary.issueBook(student, 1));

        assertEquals("Simulated save failure", ex.getMessage());
        Book book = failingLibrary.getAllBooks().iterator().next();
        assertFalse(book.isIssued());
        assertNull(book.getIssueDate());
    }

    private static class FailingRepository extends FileBookRepository {
        private final Map<Integer, Book> initialBooks;

        private FailingRepository() {
            this(Map.of());
        }

        private FailingRepository(Map<Integer, Book> initialBooks) {
            super("ignored.txt");
            this.initialBooks = initialBooks;
        }

        @Override
        public Map<Integer, Book> loadAll() {
            return new HashMap<>(initialBooks);
        }

        @Override
        public void saveAll(Collection<Book> books) {
            throw new IllegalStateException("Simulated save failure");
        }
    }
}
