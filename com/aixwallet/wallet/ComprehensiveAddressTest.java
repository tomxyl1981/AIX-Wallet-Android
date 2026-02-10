package com.aixwallet.wallet;

import java.security.MessageDigest;

public class ComprehensiveAddressTest {
    public static void main(String[] args) {
        String testMnemonic = "loop cross filter useless learn rail cheap annual dinosaur absurd friend thought";
        String expectedAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        
        System.out.println("Testing mnemonic: " + testMnemonic);
        System.out.println("Expected address: " + expectedAddress);
        
        try {
            // Get the seed using BIP39
            byte[] seed = com.aixwallet.crypto.skycoin.MnemonicUtils.mnemonicToSeed(testMnemonic, "");
            
            // Try different approaches for private key derivation
            byte[] privateKey1 = new byte[32];
            System.arraycopy(seed, 0, privateKey1, 0, Math.min(seed.length, 32));
            
            System.out.println("\nTrying different public key derivations with different version bytes:");
            
            // Try different public key derivation methods
            for (int pkMethod = 1; pkMethod <= 5; pkMethod++) {
                byte[] publicKey = null;
                
                switch (pkMethod) {
                    case 1: // SHA256 of private key
                        publicKey = MessageDigest.getInstance("SHA-256").digest(privateKey1);
                        System.out.println("\nPublic Key Method " + pkMethod + ": SHA256(privateKey)");
                        break;
                    case 2: // Double SHA256 of private key
                        byte[] temp = MessageDigest.getInstance("SHA-256").digest(privateKey1);
                        publicKey = MessageDigest.getInstance("SHA-256").digest(temp);
                        System.out.println("\nPublic Key Method " + pkMethod + ": SHA256(SHA256(privateKey))");
                        break;
                    case 3: // Use first 32 bytes of seed directly
                        byte[] seed32 = new byte[32];
                        System.arraycopy(seed, 0, seed32, 0, 32);
                        publicKey = MessageDigest.getInstance("SHA-256").digest(seed32);
                        System.out.println("\nPublic Key Method " + pkMethod + ": SHA256(first32bytesOfSeed)");
                        break;
                    case 4: // Use ECUtils
                        publicKey = com.aixwallet.crypto.skycoin.EllipticCurveUtils.derivePublicKeyFromPrivateKeyAlt(privateKey1);
                        System.out.println("\nPublic Key Method " + pkMethod + ": ECUtils.derivePublicKeyFromPrivateKeyAlt");
                        break;
                    case 5: // Use first 32 bytes of ECUtils result
                        byte[] ecPubKey = com.aixwallet.crypto.skycoin.EllipticCurveUtils.derivePublicKeyFromPrivateKeyAlt(privateKey1);
                        publicKey = new byte[32];
                        System.arraycopy(ecPubKey, 0, publicKey, 0, 32);
                        System.out.println("\nPublic Key Method " + pkMethod + ": First 32 bytes of ECUtils result");
                        break;
                }
                
                // Try different version bytes
                for (int vb = 0; vb < 256; vb++) {
                    if (vb % 32 == 0) {  // Print progress every 32 version bytes
                        System.out.print(".");
                    }
                    
                    byte versionByte = (byte) vb;
                    String address = generateAddress(publicKey, versionByte);
                    
                    if (address.equals(expectedAddress)) {
                        System.out.println("\nSUCCESS! Found match:");
                        System.out.println("  Public Key Method: " + pkMethod);
                        System.out.println("  Version Byte: 0x" + String.format("%02x", vb) + " (" + vb + ")");
                        System.out.println("  Address: " + address);
                        return;
                    }
                    
                    // If address starts with 'cd', print it as a candidate
                    if (address.startsWith("cd")) {
                        System.out.println("\nCandidate found:");
                        System.out.println("  Public Key Method: " + pkMethod);
                        System.out.println("  Version Byte: 0x" + String.format("%02x", vb) + " (" + vb + ")");
                        System.out.println("  Address: " + address);
                    }
                }
            }
            
            System.out.println("\n\nNo combination found that matches the expected address.");
            
        } catch (Exception e) {
            System.err.println("Error during testing: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static String generateAddress(byte[] publicKey, byte versionByte) throws Exception {
        // Apply the proper address generation algorithm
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
}