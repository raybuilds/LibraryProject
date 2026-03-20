import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.library.security.AuthService;
import com.library.security.Session;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    private static final Path USERS_FILE = Path.of("users.txt");
    private static final String USERS_DATA = String.join(System.lineSeparator(),
            "# username\\trole\\tsalt_base64\\tpassword_hash_base64",
            "admin\tADMIN\tQWRtaW5TYWx0MTIzNDU2Nw==\tonhHHDpzESsGU4x34tAcd2fwbbJ2AzlV7N2GEIGC7p0=",
            "student1\tSTUDENT\tU3R1ZGVudFNhbHQxMjM0NQ==\tJqnjUIBNs18ZJ9NREKcqu5Eh+IUCmR+0YUVN5pmx2sg=") + System.lineSeparator();
    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(USERS_FILE, USERS_DATA, StandardCharsets.UTF_8);
    }

    @Test
    void authenticatesValidStudentCredentials() {
        AuthService auth = new AuthService();
        char[] password = "1234".toCharArray();
        try {
            Optional<Session> session = auth.authenticateSession("student1", password);
            assertTrue(session.isPresent());
            assertEquals(AuthService.Role.STUDENT, session.get().getRole());
            assertEquals("student1", session.get().getUsername());
        } finally {
            for (int i = 0; i < password.length; i++) password[i] = '\0';
        }
    }

    @Test
    void locksAccountAfterFiveFailedAttempts() {
        AuthService auth = new AuthService();

        for (int i = 0; i < 5; i++) {
            char[] wrong = "bad-pass".toCharArray();
            try {
                assertTrue(auth.authenticateSession("student1", wrong).isEmpty());
            } finally {
                for (int j = 0; j < wrong.length; j++) wrong[j] = '\0';
            }
        }

        Optional<LocalDateTime> lockout = auth.getLockoutUntil("student1");
        assertTrue(lockout.isPresent());

        char[] correct = "1234".toCharArray();
        try {
            assertTrue(auth.authenticateSession("student1", correct).isEmpty());
        } finally {
            for (int i = 0; i < correct.length; i++) correct[i] = '\0';
        }
    }

    @Test
    void rejectsExistingMalformedUsersFileInsteadOfSeedingDefaults() throws Exception {
        Path malformedUsersFile = tempDir.resolve("users-malformed.txt");
        Files.writeString(malformedUsersFile, "# broken file" + System.lineSeparator(), StandardCharsets.UTF_8);

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> new AuthService(malformedUsersFile.toString()));

        assertTrue(ex.getMessage().contains("could not be loaded safely"));
        String fileContents = Files.readString(malformedUsersFile, StandardCharsets.UTF_8);
        assertFalse(fileContents.contains("admin\tADMIN"));
    }
}
