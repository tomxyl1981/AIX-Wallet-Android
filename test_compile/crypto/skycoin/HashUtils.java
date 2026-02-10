package com.aixwallet.crypto.skycoin;

import java.security.MessageDigest;

/**
 * Hash utilities for Skycoin wallet operations
 */
public class HashUtils {
    
    /**
     * Generates a wallet ID from a seed and label
     * 
     * @param seed The seed to generate the wallet ID from
     * @param label The label for the wallet
     * @return The generated wallet ID
     */
    public static String generateWalletId(String seed, String label) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            
            // Combine seed and label
            String combined = seed + label;
            byte[] hash = digest.digest(combined.getBytes("UTF-8"));
            
            // Convert to hex string and take first 32 chars
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            return hexString.toString().substring(0, 32);
        } catch (Exception e) {
            throw new RuntimeException("Wallet ID generation failed", e);
        }
    }
    
    /**
     * Performs SHA-256 hash on the input
     * 
     * @param input The input to hash
     * @return The SHA-256 hash of the input
     */
    public static byte[] sha256(byte[] input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(input);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 hashing failed", e);
        }
    }
    
    /**
     * Performs double SHA-256 hash on the input
     * 
     * @param input The input to hash
     * @return The double SHA-256 hash of the input
     */
    public static byte[] doubleSha256(byte[] input) {
        return sha256(sha256(input));
    }
}