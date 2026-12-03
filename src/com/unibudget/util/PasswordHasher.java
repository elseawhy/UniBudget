package com.unibudget.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Hashes user passwords using SHA-256 hex encoding.
 */
public final class PasswordHasher {

    private PasswordHasher() {
    }

    public static String hashPassword(String plainTextPassword) {
        if (plainTextPassword == null) {
            throw new IllegalArgumentException("Password must not be null.");
        }
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = messageDigest.digest(plainTextPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexBuilder = new StringBuilder(hashBytes.length * 2);
            for (byte hashByte : hashBytes) {
                hexBuilder.append(String.format("%02x", hashByte));
            }
            return hexBuilder.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is not available.", exception);
        }
    }

    public static boolean verifyPassword(String plainTextPassword, String expectedHash) {
        if (plainTextPassword == null || expectedHash == null) {
            return false;
        }
        return hashPassword(plainTextPassword).equalsIgnoreCase(expectedHash.trim());
    }
}
