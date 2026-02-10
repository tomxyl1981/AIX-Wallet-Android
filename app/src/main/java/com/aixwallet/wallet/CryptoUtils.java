
package com.aixwallet.wallet;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Simple cryptographic utilities for wallet operations.
 * In a production application, use more robust security measures.
 */
public class CryptoUtils {

    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
    private static final String SECRET_KEY_ALGORITHM = "AES";
    private static final int KEY_SIZE = 256;
    private static final int IV_SIZE = 16;

    /**
     * Generate a random initialization vector (IV)
     * @return Random IV bytes
     */
    public static byte[] generateIv() {
        byte[] iv = new byte[IV_SIZE];
        new SecureRandom().nextBytes(iv);
        return iv;
    }

    /**
     * Encrypt data using AES with CBC mode
     * @param data Data to encrypt
     * @param password Password to use for encryption
     * @param iv Initialization vector
     * @return Base64 encoded encrypted data
     * @throws Exception if encryption fails
     */
    public static String encrypt(String data, String password, byte[] iv) throws Exception {
        // Derive a key from the password (in a real app, use PBKDF2 or similar)
        byte[] keyBytes = deriveKey(password);
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, SECRET_KEY_ALGORITHM);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);

        byte[] encrypted = cipher.doFinal(data.getBytes());

        // Combine IV and encrypted data
        byte[] combined = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);

        return Base64.getEncoder().encodeToString(combined);
    }

    /**
     * Decrypt data encrypted with AES/CBC
     * @param encryptedData Base64 encoded encrypted data with IV
     * @param password Password used for encryption
     * @return Decrypted data
     * @throws Exception if decryption fails
     */
    public static String decrypt(String encryptedData, String password) throws Exception {
        byte[] combined = Base64.getDecoder().decode(encryptedData);

        // Extract IV (first 16 bytes)
        byte[] iv = new byte[IV_SIZE];
        System.arraycopy(combined, 0, iv, 0, IV_SIZE);

        // Extract actual encrypted data
        byte[] encrypted = new byte[combined.length - IV_SIZE];
        System.arraycopy(combined, IV_SIZE, encrypted, 0, encrypted.length);

        // Derive key from password
        byte[] keyBytes = deriveKey(password);
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, SECRET_KEY_ALGORITHM);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec);

        byte[] decrypted = cipher.doFinal(encrypted);
        return new String(decrypted);
    }

    /**
     * Derive a key from password (simplified version)
     * In a real application, use PBKDF2 with proper iteration count
     * @param password Password to derive key from
     * @return Derived key bytes
     */
    private static byte[] deriveKey(String password) {
        try {
            byte[] key = new byte[KEY_SIZE / 8];
            
            if (password == null || password.isEmpty()) {
                // Use a default key for empty passwords
                java.util.Arrays.fill(key, (byte) 0);
                return key;
            }
            
            byte[] passwordBytes = password.getBytes("UTF-8");

            // Fill the key with password bytes and some padding
            for (int i = 0; i < key.length; i++) {
                key[i] = (byte) (passwordBytes[i % passwordBytes.length] ^ (i % 256));
            }

            return key;
        } catch (Exception e) {
            throw new RuntimeException("Failed to derive key", e);
        }
    }
}
