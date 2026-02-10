package com.aixwallet.crypto.skycoin;

import java.security.MessageDigest;

/**
 * Checksum utilities for Skycoin addresses
 * Implements double SHA-256 checksum algorithm used in Skycoin
 */
public class ChecksumUtils {
    
    /**
     * Calculates a 4-byte checksum using double SHA-256
     * This is the same algorithm used in Bitcoin and Skycoin
     * 
     * @param data The input data to calculate checksum for
     * @return A 4-byte checksum
     */
    public static byte[] calculateChecksum(byte[] data) {
        try {
            // First SHA-256
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] firstHash = digest.digest(data);
            
            // Second SHA-256
            byte[] secondHash = digest.digest(firstHash);
            
            // Take first 4 bytes as checksum
            byte[] checksum = new byte[4];
            System.arraycopy(secondHash, 0, checksum, 0, 4);
            
            return checksum;
        } catch (Exception e) {
            throw new RuntimeException("Checksum calculation failed", e);
        }
    }
    
    /**
     * Validates a checksum against the provided data
     * 
     * @param data The original data (without checksum)
     * @param providedChecksum The checksum to validate
     * @return True if the checksum is valid, false otherwise
     */
    public static boolean validateChecksum(byte[] data, byte[] providedChecksum) {
        if (providedChecksum.length != 4) {
            return false;
        }
        
        byte[] calculatedChecksum = calculateChecksum(data);
        
        for (int i = 0; i < 4; i++) {
            if (calculatedChecksum[i] != providedChecksum[i]) {
                return false;
            }
        }
        
        return true;
    }
}