package com.library.tools;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class UserPasswordTool {

    private static final int ITERATIONS = 65536;
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 16;

    public static void main(String[] args) {
        if (args.length != 1 || args[0].trim().isEmpty()) {
            System.out.println("Usage: java UserPasswordTool <password>");
            return;
        }

        String passwordArg = args[0];
        char[] password = passwordArg.toCharArray();
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);

        try {
            byte[] hash = hashPassword(password, salt);
            String saltB64 = Base64.getEncoder().encodeToString(salt);
            String hashB64 = Base64.getEncoder().encodeToString(hash);

            System.out.println("salt_base64=" + saltB64);
            System.out.println("password_hash_base64=" + hashB64);
            System.out.println("users.txt format:");
            System.out.println("<username>\\t<ROLE>\\t" + saltB64 + "\\t" + hashB64);
        } finally {
            for (int i = 0; i < password.length; i++) {
                password[i] = '\0';
            }
            for (int i = 0; i < salt.length; i++) {
                salt[i] = 0;
            }
        }
    }

    private static byte[] hashPassword(char[] password, byte[] salt) {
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
}
