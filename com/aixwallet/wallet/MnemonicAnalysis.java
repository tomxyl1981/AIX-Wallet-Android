package com.aixwallet.wallet;

import java.security.MessageDigest;

public class MnemonicAnalysis {
    public static void main(String[] args) {
        String testMnemonic = "loop cross filter useless learn rail cheap annual dinosaur absurd friend thought";
        
        System.out.println("Analyzing mnemonic: " + testMnemonic);
        
        try {
            // Method 1: Standard BIP39 using the MnemonicUtils
            byte[] seed1 = com.aixwallet.crypto.skycoin.MnemonicUtils.mnemonicToSeed(testMnemonic, "");
            System.out.println("Method 1 - BIP39 seed (hex): " + bytesToHex(seed1));
            
            // Method 2: Direct SHA256 of mnemonic
            byte[] seed2 = MessageDigest.getInstance("SHA-256").digest(testMnemonic.getBytes("UTF-8"));
            System.out.println("Method 2 - Direct SHA256 of mnemonic (hex): " + bytesToHex(seed2));
            
            // Method 3: SHA256 of mnemonic with some salt
            byte[] seed3 = MessageDigest.getInstance("SHA-256").digest((testMnemonic + "skycoin").getBytes("UTF-8"));
            System.out.println("Method 3 - SHA256 of mnemonic+'skycoin' (hex): " + bytesToHex(seed3));
            
            // Method 4: SHA256 of mnemonic with "AIX" appended
            byte[] seed4 = MessageDigest.getInstance("SHA-256").digest((testMnemonic + "AIX").getBytes("UTF-8"));
            System.out.println("Method 4 - SHA256 of mnemonic+'AIX' (hex): " + bytesToHex(seed4));
            
            // Method 5: Just the raw bytes of the mnemonic
            byte[] seed5 = testMnemonic.getBytes("UTF-8");
            System.out.println("Method 5 - Raw bytes of mnemonic (hex): " + bytesToHex(seed5));
            
            // Let's also check the expected address characteristics
            String expectedAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
            System.out.println("\nExpected address: " + expectedAddress);
            System.out.println("Address length: " + expectedAddress.length());
            System.out.println("Starts with: '" + expectedAddress.substring(0, 2) + "'");
            
            // The address starts with 'cd', which suggests a specific version byte
            // Let's try to reverse engineer what version byte would give us an address starting with 'cd'
            System.out.println("\nTrying to find version byte that produces address starting with 'cd':");
            
            // Use the first method (BIP39) as the seed
            for (int i = 0; i < 256; i++) {
                byte versionByte = (byte) i;
                
                // Use first 32 bytes of the seed as private key
                byte[] privateKey = new byte[32];
                System.arraycopy(seed1, 0, privateKey, 0, Math.min(seed1.length, 32));
                
                // Generate public key using SHA256 of private key (simplified)
                byte[] publicKey = MessageDigest.getInstance("SHA-256").digest(privateKey);
                
                // Apply double SHA256
                byte[] sha256_1 = MessageDigest.getInstance("SHA-256").digest(publicKey);
                byte[] sha256_2 = MessageDigest.getInstance("SHA-256").digest(sha256_1);
                
                // Apply RIPEMD160
                byte[] ripemd160Hash = com.aixwallet.crypto.skycoin.RipeMD160.hash(sha256_2);
                
                // Add version byte
                byte[] versionPrefixed = new byte[ripemd160Hash.length + 1];
                versionPrefixed[0] = versionByte;
                System.arraycopy(ripemd160Hash, 0, versionPrefixed, 1, ripemd160Hash.length);
                
                // Calculate checksum
                byte[] checksum = com.aixwallet.crypto.skycoin.ChecksumUtils.calculateChecksum(versionPrefixed);
                
                // Combine all
                byte[] addressBytes = new byte[versionPrefixed.length + checksum.length];
                System.arraycopy(versionPrefixed, 0, addressBytes, 0, versionPrefixed.length);
                System.arraycopy(checksum, 0, addressBytes, versionPrefixed.length, checksum.length);
                
                // Base58 encode
                String address = com.aixwallet.crypto.skycoin.Base58.encode(addressBytes);
                
                if (address.startsWith("cd")) {
                    System.out.printf("Found address starting with 'cd' using version 0x%02x: %s\n", i, address);
                    if (address.equals(expectedAddress)) {
                        System.out.println("SUCCESS: Found exact match!");
                        return;
                    }
                }
            }
            
            System.out.println("No version byte found that produces an address starting with 'cd'.");
            
        } catch (Exception e) {
            System.err.println("Error during analysis: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
}