package com.aixwallet.crypto.skycoin;

import java.security.SecureRandom;

/**
 * Skycoin wallet implementation following the Bitcoin address generation standard
 * but adapted for Skycoin specifications
 */
public class SkycoinWallet {
    private String address;
    private String publicKey;
    private String privateKey;
    private String seed;

    /**
     * Creates a new Skycoin wallet from a seed
     *
     * @param seed The seed to create the wallet from
     * @param label A label for the wallet
     */
    public SkycoinWallet(String seed, String label) {
        this.seed = seed;
        this.privateKey = generatePrivateKey(seed);
        this.publicKey = generatePublicKey(this.privateKey);
        this.address = generateAddress(this.publicKey);
    }

    /**
     * Generates a private key from the seed
     *
     * @param seed The seed to generate the private key from
     * @return The generated private key
     */
    private String generatePrivateKey(String seed) {
        try {
            // Use SHA-256 to generate a deterministic private key from the seed
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(seed.getBytes("UTF-8"));
            return bytesToHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("Private key generation failed", e);
        }
    }

    /**
     * Generates a public key from the private key
     *
     * @param privateKey The private key to generate the public key from
     * @return The generated public key
     */
    private String generatePublicKey(String privateKey) {
        try {
            // In a real implementation, this would involve elliptic curve math
            // For now, we'll simulate with a hash of the private key
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(privateKey.getBytes("UTF-8"));
            return "pub_" + bytesToHex(hash).substring(0, 64);
        } catch (Exception e) {
            throw new RuntimeException("Public key generation failed", e);
        }
    }

    /**
     * Generates an address from the public key using the Bitcoin address algorithm:
     * 1. Perform SHA-256 hashing on the public key
     * 2. Perform RIPEMD-160 hashing on the result of SHA-256
     * 3. Add version byte (0x00 for mainnet addresses)
     * 4. Calculate checksum using double SHA-256
     * 5. Concatenate version + RIPEMD-160 + checksum
     * 6. Encode in Base58
     *
     * @param publicKey The public key to generate the address from
     * @return The generated address
     */
    private String generateAddress(String publicKey) {
        try {
            // Step 1: Hash the public key with SHA-256
            byte[] pubKeyBytes = publicKey.getBytes("UTF-8");
            byte[] sha256Hash = java.security.MessageDigest.getInstance("SHA-256").digest(pubKeyBytes);

            // Step 2: Perform RIPEMD-160 on the SHA-256 result
            byte[] ripeMd160Hash = RipeMD160.hash(sha256Hash);

            // Step 3: Add version byte (0x00 for mainnet)
            byte[] versionPrefixed = new byte[ripeMd160Hash.length + 1];
            versionPrefixed[0] = 0x00; // Mainnet version byte for Skycoin
            System.arraycopy(ripeMd160Hash, 0, versionPrefixed, 1, ripeMd160Hash.length);

            // Step 4: Calculate checksum using double SHA-256
            byte[] checksum = ChecksumUtils.calculateChecksum(versionPrefixed);

            // Step 5: Concatenate version + RIPEMD-160 + checksum
            byte[] addressBytes = new byte[versionPrefixed.length + checksum.length];
            System.arraycopy(versionPrefixed, 0, addressBytes, 0, versionPrefixed.length);
            System.arraycopy(checksum, 0, addressBytes, versionPrefixed.length, checksum.length);

            // Step 6: Encode in Base58
            return Base58.encode(addressBytes);
        } catch (Exception e) {
            throw new RuntimeException("Address generation failed", e);
        }
    }

    /**
     * Gets the wallet address
     *
     * @return The wallet address
     */
    public String getAddress() {
        return address;
    }

    /**
     * Gets the public key
     *
     * @return The public key
     */
    public String getPublicKey() {
        return publicKey;
    }

    /**
     * Gets the private key
     *
     * @return The private key
     */
    public String getPrivateKey() {
        return privateKey;
    }

    /**
     * Gets the seed
     *
     * @return The seed
     */
    public String getSeed() {
        return seed;
    }

    /**
     * Converts bytes to hexadecimal string
     *
     * @param bytes The bytes to convert
     * @return The hexadecimal representation
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    /**
     * Generates a new random seed
     *
     * @return A new random seed
     */
    public static String generateSeed() {
        byte[] seedBytes = new byte[32]; // 256 bits
        new SecureRandom().nextBytes(seedBytes);
        return bytesToHex(seedBytes);
    }
}