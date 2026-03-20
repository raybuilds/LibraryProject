package com.library.security;

import com.library.util.AuditLogger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class AuthService {

    public enum Role {
        ADMIN,
        STUDENT
    }

    private static final int ITERATIONS = 65536;
    private static final int KEY_BITS = 256;
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 10;
    private static final String USERS_FILE_NAME = "users.txt";
    private final String usersFileName;
    private final Map<String, UserRecord> users = new HashMap<>();
    private final Map<String, Integer> failedAttempts = new HashMap<>();
    private final Map<String, LocalDateTime> lockedUntil = new HashMap<>();

    public AuthService() {
        this(USERS_FILE_NAME);
    }

    public AuthService(String usersFileName) {
        this.usersFileName = usersFileName == null || usersFileName.trim().isEmpty()
                ? USERS_FILE_NAME
                : usersFileName;
        File usersFile = new File(this.usersFileName);
        if (!usersFile.exists()) {
            seedDefaultUsers();
            saveUsersToFile();
            return;
        }

        if (!loadUsersFromFile()) {
            throw new IllegalStateException(
                    "Users file exists but could not be loaded safely: " + this.usersFileName);
        }
    }

    public Optional<Role> authenticate(String username, char[] password) {
        Optional<Session> session = authenticateSession(username, password);
        return session.map(Session::getRole);
    }

    public Optional<Session> authenticateSession(String username, char[] password) {
        if (username == null || password == null || password.length == 0) return Optional.empty();

        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        if (isLocked(normalizedUsername)) {
            LocalDateTime until = lockedUntil.get(normalizedUsername);
            AuditLogger.log("AUTH_LOCKED",
                    "username=" + normalizedUsername + ", locked_until=" + until);
            return Optional.empty();
        }

        UserRecord record = users.get(normalizedUsername);
        if (record == null) {
            registerFailure(normalizedUsername);
            AuditLogger.log("AUTH_FAIL", "username=" + normalizedUsername);
            return Optional.empty();
        }

        byte[] actualHash = hashPassword(password, record.salt);
        try {
            boolean matches = MessageDigest.isEqual(actualHash, record.passwordHash);
            if (matches) {
                clearFailures(normalizedUsername);
                AuditLogger.log("AUTH_SUCCESS", "username=" + normalizedUsername + ", role=" + record.role);
                return Optional.of(new Session(normalizedUsername, record.role));
            }
            registerFailure(normalizedUsername);
            AuditLogger.log("AUTH_FAIL", "username=" + normalizedUsername);
            return Optional.empty();
        } finally {
            Arrays.fill(actualHash, (byte) 0);
        }
    }

    public Optional<LocalDateTime> getLockoutUntil(String username) {
        if (username == null) return Optional.empty();
        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        if (!isLocked(normalizedUsername)) return Optional.empty();
        return Optional.ofNullable(lockedUntil.get(normalizedUsername));
    }

    private void seedDefaultUsers() {
        users.put("admin", new UserRecord(
                Role.ADMIN,
                Base64.getDecoder().decode("QWRtaW5TYWx0MTIzNDU2Nw=="),
                Base64.getDecoder().decode("onhHHDpzESsGU4x34tAcd2fwbbJ2AzlV7N2GEIGC7p0=")));

        users.put("student1", new UserRecord(
                Role.STUDENT,
                Base64.getDecoder().decode("U3R1ZGVudFNhbHQxMjM0NQ=="),
                Base64.getDecoder().decode("JqnjUIBNs18ZJ9NREKcqu5Eh+IUCmR+0YUVN5pmx2sg=")));
    }

    private boolean loadUsersFromFile() {
        File file = new File(usersFileName);
        if (!file.exists()) return false;

        users.clear();
        try (BufferedReader br = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = br.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

                try {
                    String[] parts = line.split("\t", -1);
                    if (parts.length != 4) throw new IllegalArgumentException("Expected 4 fields");

                    String username = parts[0].trim().toLowerCase(Locale.ROOT);
                    if (username.isEmpty()) throw new IllegalArgumentException("Username missing");

                    Role role = Role.valueOf(parts[1].trim().toUpperCase(Locale.ROOT));
                    byte[] salt = Base64.getDecoder().decode(parts[2].trim());
                    byte[] hash = Base64.getDecoder().decode(parts[3].trim());
                    if (salt.length == 0 || hash.length == 0) throw new IllegalArgumentException("Invalid salt/hash");

                    users.put(username, new UserRecord(role, salt, hash));
                } catch (Exception ex) {
                    System.err.println("Skipping malformed user record: " + line);
                }
            }
        } catch (Exception ex) {
            System.err.println("Error loading users file: " + ex.getMessage());
            users.clear();
            return false;
        }

        return !users.isEmpty();
    }

    private void saveUsersToFile() {
        Path target = Path.of(usersFileName);
        Path temp = Path.of(usersFileName + ".tmp");

        List<String> usernames = new ArrayList<>(users.keySet());
        usernames.sort(String::compareTo);

        try (BufferedWriter bw = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            bw.write("# username\\trole\\tsalt_base64\\tpassword_hash_base64");
            bw.newLine();

            for (String username : usernames) {
                UserRecord record = users.get(username);
                bw.write(username + "\t" + record.role.name() + "\t"
                        + Base64.getEncoder().encodeToString(record.salt) + "\t"
                        + Base64.getEncoder().encodeToString(record.passwordHash));
                bw.newLine();
            }

            bw.flush();
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception ex) {
            try {
                Files.deleteIfExists(temp);
            } catch (Exception ignored) {
            }
            throw new IllegalStateException("Error saving users file: " + ex.getMessage(), ex);
        }
    }

    private byte[] hashPassword(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing failed", e);
        } finally {
            spec.clearPassword();
        }
    }

    private boolean isLocked(String normalizedUsername) {
        LocalDateTime until = lockedUntil.get(normalizedUsername);
        if (until == null) return false;
        if (LocalDateTime.now().isBefore(until)) return true;

        lockedUntil.remove(normalizedUsername);
        failedAttempts.remove(normalizedUsername);
        return false;
    }

    private void registerFailure(String normalizedUsername) {
        int failures = failedAttempts.getOrDefault(normalizedUsername, 0) + 1;
        failedAttempts.put(normalizedUsername, failures);
        if (failures >= MAX_FAILED_ATTEMPTS) {
            LocalDateTime until = LocalDateTime.now().plusMinutes(LOCKOUT_MINUTES);
            lockedUntil.put(normalizedUsername, until);
            AuditLogger.log("AUTH_LOCKOUT",
                    "username=" + normalizedUsername + ", locked_until=" + until);
        }
    }

    private void clearFailures(String normalizedUsername) {
        failedAttempts.remove(normalizedUsername);
        lockedUntil.remove(normalizedUsername);
    }

    private static class UserRecord {
        private final Role role;
        private final byte[] salt;
        private final byte[] passwordHash;

        private UserRecord(Role role, byte[] salt, byte[] passwordHash) {
            this.role = role;
            this.salt = salt;
            this.passwordHash = passwordHash;
        }
    }
}
