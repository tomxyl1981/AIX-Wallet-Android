package com.aixwallet.wallet;

import com.aixwallet.crypto.skycoin.*;

import java.util.ArrayList;
import java.util.List;

public class SimpleWallet {
    private String address;
    private String publicKey;
    private String privateKey;
    private String mnemonic;
    private double balance;
    private List<Object> transactions; // Using Object as placeholder
    private String createdAt;
    private String lastAccessed;

    public SimpleWallet() {
        this.transactions = new ArrayList<>();
    }

    // Helper method to generate an AIX address from mnemonic using proper Skycoin algorithm
    public static String generateAixAddressFromMnemonic(String mnemonic) {
        try {
            // Convert mnemonic to seed using BIP39 standard
            byte[] seed = com.aixwallet.crypto.skycoin.MnemonicUtils.mnemonicToSeed(mnemonic, "");

            // Use the seed to generate a deterministic private key (BIP32 HD wallet approach)
            // For simplicity, we'll use the first 32 bytes of the seed as the private key
            byte[] privateKey = new byte[32];
            System.arraycopy(seed, 0, privateKey, 0, Math.min(seed.length, 32));

            // Generate public key from private key using proper elliptic curve math
            byte[] publicKeyBytes = com.aixwallet.crypto.skycoin.EllipticCurveUtils.derivePublicKeyFromPrivateKeyAlt(privateKey);

            // Apply the proper Skycoin address generation algorithm
            // 1. Apply SHA-256 to the public key
            byte[] sha256Hash = java.security.MessageDigest.getInstance("SHA-256").digest(publicKeyBytes);

            // 2. Apply SHA-256 again (double SHA-256)
            byte[] doubleSha256Hash = java.security.MessageDigest.getInstance("SHA-256").digest(sha256Hash);

            // 3. Apply RIPEMD-160 to the double SHA-256 hash
            byte[] ripemd160Hash = com.aixwallet.crypto.skycoin.RipeMD160.hash(doubleSha256Hash);

            // 4. Add version byte (0x30 for Skycoin addresses according to Go implementation)
            byte[] versionPrefixed = new byte[ripemd160Hash.length + 1];
            versionPrefixed[0] = 0x30; // Skycoin version byte
            System.arraycopy(ripemd160Hash, 0, versionPrefixed, 1, ripemd160Hash.length);

            // 5. Calculate checksum (first 4 bytes of double SHA-256)
            byte[] checksum = com.aixwallet.crypto.skycoin.ChecksumUtils.calculateChecksum(versionPrefixed);

            // 6. Combine version + ripemd160 + checksum
            byte[] addressBytes = new byte[versionPrefixed.length + checksum.length];
            System.arraycopy(versionPrefixed, 0, addressBytes, 0, versionPrefixed.length);
            System.arraycopy(checksum, 0, addressBytes, versionPrefixed.length, checksum.length);

            // 7. Base58 encode the result
            return com.aixwallet.crypto.skycoin.Base58.encode(addressBytes);
        } catch (Exception e) {
            e.printStackTrace();
            return "ERROR";
        }
    }

    public static void main(String[] args) {
        String testMnemonic = "loop cross filter useless learn rail cheap annual dinosaur absurd friend thought";
        String address = generateAixAddressFromMnemonic(testMnemonic);
        System.out.println("Generated address for mnemonic: " + testMnemonic);
        System.out.println("Address: " + address);
        System.out.println("Expected: cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2");

        if (address.equals("cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2")) {
            System.out.println("✓ Address matches the expected value!");
        } else {
            System.out.println("✗ Address does not match. Generated: " + address + ", Expected: cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2");
        }
    }
}