import com.library.repository.FileBookRepository;
import com.library.security.AuthService;
import com.library.security.Session;
import com.library.service.LibraryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityAuditIntegrationTest {

    @TempDir
    Path tempDir;

    private Path usersFile;
    private Path auditFile;

    @BeforeEach
    void setUp() throws Exception {
        usersFile = tempDir.resolve("users-test.txt");
        auditFile = tempDir.resolve("audit-test.log");
        Files.writeString(usersFile, usersData(), StandardCharsets.UTF_8);
        System.setProperty("library.audit.file", auditFile.toString());
    }

    @AfterEach
    void tearDown() {
        System.clearProperty("library.audit.file");
    }

    @Test
    void authSuccessAndFailureAreAudited() throws Exception {
        AuthService auth = new AuthService(usersFile.toString());

        char[] wrong = "bad-pass".toCharArray();
        char[] correct = "1234".toCharArray();
        try {
            assertTrue(auth.authenticateSession("student1", wrong).isEmpty());
            assertTrue(auth.authenticateSession("student1", correct).isPresent());
        } finally {
            clear(wrong);
            clear(correct);
        }

        List<String> logs = Files.readAllLines(auditFile, StandardCharsets.UTF_8);
        assertTrue(logs.stream().anyMatch(line -> line.contains("AUTH_FAIL") && line.contains("username=student1")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("AUTH_SUCCESS") && line.contains("username=student1")));
    }

    @Test
    void lockoutIsAuditedAndExposed() throws Exception {
        AuthService auth = new AuthService(usersFile.toString());

        for (int i = 0; i < 5; i++) {
            char[] wrong = "wrong".toCharArray();
            try {
                assertTrue(auth.authenticateSession("student1", wrong).isEmpty());
            } finally {
                clear(wrong);
            }
        }

        Optional<LocalDateTime> lockout = auth.getLockoutUntil("student1");
        assertTrue(lockout.isPresent());

        char[] correct = "1234".toCharArray();
        try {
            assertTrue(auth.authenticateSession("student1", correct).isEmpty());
        } finally {
            clear(correct);
        }

        List<String> logs = Files.readAllLines(auditFile, StandardCharsets.UTF_8);
        assertTrue(logs.stream().anyMatch(line -> line.contains("AUTH_LOCKOUT") && line.contains("username=student1")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("AUTH_LOCKED") && line.contains("username=student1")));
    }

    @Test
    void serviceActionsUseSessionAndAuditBookEvents() throws Exception {
        AuthService auth = new AuthService(usersFile.toString());
        Path booksFile = tempDir.resolve("books-service.txt");
        LibraryService service = new LibraryService(new FileBookRepository(booksFile.toString()));

        char[] adminPass = "admin123".toCharArray();
        char[] studentPass = "1234".toCharArray();
        Session admin;
        Session student;
        try {
            admin = auth.authenticateSession("admin", adminPass).orElseThrow();
            student = auth.authenticateSession("student1", studentPass).orElseThrow();
        } finally {
            clear(adminPass);
            clear(studentPass);
        }

        service.addBook(admin, "Domain-Driven Design", "Eric Evans");
        assertTrue(service.issueBook(student, 1));
        assertTrue(service.returnBook(student, 1));
        assertTrue(service.removeBook(admin, 1));

        List<String> logs = Files.readAllLines(auditFile, StandardCharsets.UTF_8);
        assertTrue(logs.stream().anyMatch(line -> line.contains("BOOK_ADD") && line.contains("user=admin")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("BOOK_ISSUE") && line.contains("user=student1")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("BOOK_RETURN") && line.contains("user=student1")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("BOOK_REMOVE") && line.contains("user=admin")));
        assertEquals(0, service.getAllBooks().size());
    }

    private static String usersData() {
        return String.join(System.lineSeparator(),
                "# username\\trole\\tsalt_base64\\tpassword_hash_base64",
                "admin\tADMIN\tQWRtaW5TYWx0MTIzNDU2Nw==\tonhHHDpzESsGU4x34tAcd2fwbbJ2AzlV7N2GEIGC7p0=",
                "student1\tSTUDENT\tU3R1ZGVudFNhbHQxMjM0NQ==\tJqnjUIBNs18ZJ9NREKcqu5Eh+IUCmR+0YUVN5pmx2sg=") + System.lineSeparator();
    }

    private static void clear(char[] value) {
        for (int i = 0; i < value.length; i++) {
            value[i] = '\0';
        }
    }
}
