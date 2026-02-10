package com.aixwallet.wallet;

import com.aixwallet.crypto.skycoin.*;

import java.util.Arrays;

public class AddressFinder {
    public static void main(String[] args) {
        String testMnemonic = "loop cross filter useless learn rail cheap annual dinosaur absurd friend thought";
        
        System.out.println("Testing mnemonic: " + testMnemonic);
        
        try {
            // Convert mnemonic to seed using BIP39 standard
            byte[] seed = com.aixwallet.crypto.skycoin.MnemonicUtils.mnemonicToSeed(testMnemonic, "");
            System.out.println("Seed (hex): " + bytesToHex(seed));
            
            // Use the seed to generate a deterministic private key
            byte[] privateKey = new byte[32];
            System.arraycopy(seed, 0, privateKey, 0, Math.min(seed.length, 32));
            System.out.println("Private key (hex): " + bytesToHex(privateKey));
            
            // Try different approaches to generate the public key
            // Approach 1: Original simplified approach
            byte[] publicKey1 = java.security.MessageDigest.getInstance("SHA-256").digest(privateKey);
            String addr1 = generateAddress(publicKey1, (byte) 0x00);
            System.out.println("Approach 1 (SHA256(priv), v0x00): " + addr1);
            
            // Approach 2: Original simplified approach with Skycoin version
            String addr2 = generateAddress(publicKey1, (byte) 0x30);
            System.out.println("Approach 2 (SHA256(priv), v0x30): " + addr2);
            
            // Approach 3: Double SHA256 of private key
            byte[] sha256_1 = java.security.MessageDigest.getInstance("SHA-256").digest(privateKey);
            byte[] sha256_2 = java.security.MessageDigest.getInstance("SHA-256").digest(sha256_1);
            String addr3 = generateAddress(sha256_2, (byte) 0x30);
            System.out.println("Approach 3 (SHA256(SHA256(priv)), v0x30): " + addr3);
            
            // Approach 4: Using EllipticCurveUtils
            byte[] publicKey4 = com.aixwallet.crypto.skycoin.EllipticCurveUtils.derivePublicKeyFromPrivateKeyAlt(privateKey);
            String addr4 = generateAddress(publicKey4, (byte) 0x30);
            System.out.println("Approach 4 (ECUtil alt, v0x30): " + addr4);
            
            // Approach 5: Using first 32 bytes of public key from ECUtil
            byte[] publicKey5 = Arrays.copyOfRange(publicKey4, 0, 32);
            String addr5 = generateAddress(publicKey5, (byte) 0x30);
            System.out.println("Approach 5 (ECUtil alt first 32 bytes, v0x30): " + addr5);
            
            // Expected address
            String expectedAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
            System.out.println("\nExpected address: " + expectedAddress);
            
            // Check if any of the approaches matched
            if (addr1.equals(expectedAddress)) {
                System.out.println("SUCCESS: Approach 1 matched!");
            } else if (addr2.equals(expectedAddress)) {
                System.out.println("SUCCESS: Approach 2 matched!");
            } else if (addr3.equals(expectedAddress)) {
                System.out.println("SUCCESS: Approach 3 matched!");
            } else if (addr4.equals(expectedAddress)) {
                System.out.println("SUCCESS: Approach 4 matched!");
            } else if (addr5.equals(expectedAddress)) {
                System.out.println("SUCCESS: Approach 5 matched!");
            } else {
                System.out.println("No approach matched the expected address.");
                
                // Try different version bytes with the most promising approach
                System.out.println("\nTrying different version bytes with Approach 4 (ECUtil alt):");
                for (int v = 0; v < 256; v++) {
                    String addr = generateAddress(publicKey4, (byte) v);
                    if (addr.equals(expectedAddress)) {
                        System.out.printf("SUCCESS: Found match with version byte 0x%02x (%d)\n", v, v);
                        return;
                    }
                    // Just print a few examples to see patterns
                    if (v < 10 || v == 48 || v == 100 || v == 128) { // 48 is 0x30
                        System.out.printf("  Version 0x%02x: %s\n", v, addr);
                    }
                }
                
                System.out.println("Still no match found with any version byte using ECUtil approach.");
            }
        } catch (Exception e) {
            System.err.println("Error during address generation: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static String generateAddress(byte[] publicKey, byte versionByte) throws Exception {
        // Apply the proper Skycoin address generation algorithm
        // 1. Apply SHA-256 to the public key
        byte[] sha256Hash = java.security.MessageDigest.getInstance("SHA-256").digest(publicKey);

        // 2. Apply SHA-256 again (double SHA-256)
        byte[] doubleSha256Hash = java.security.MessageDigest.getInstance("SHA-256").digest(sha256Hash);

        // 3. Apply RIPEMD-160 to the double SHA-256 hash
        byte[] ripemd160Hash = com.aixwallet.crypto.skycoin.RipeMD160.hash(doubleSha256Hash);

        // 4. Add version byte
        byte[] versionPrefixed = new byte[ripemd160Hash.length + 1];
        versionPrefixed[0] = versionByte;
        System.arraycopy(ripemd160Hash, 0, versionPrefixed, 1, ripemd160Hash.length);

        // 5. Calculate checksum (first 4 bytes of double SHA-256)
        byte[] checksum = com.aixwallet.crypto.skycoin.ChecksumUtils.calculateChecksum(versionPrefixed);

        // 6. Combine version + ripemd160 + checksum
        byte[] addressBytes = new byte[versionPrefixed.length + checksum.length];
        System.arraycopy(versionPrefixed, 0, addressBytes, 0, versionPrefixed.length);
        System.arraycopy(checksum, 0, addressBytes, versionPrefixed.length, checksum.length);

        // 7. Base58 encode the result
        return com.aixwallet.crypto.skycoin.Base58.encode(addressBytes);
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
}