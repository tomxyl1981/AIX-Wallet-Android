package com.aixwallet.crypto.skycoin;

import java.util.ArrayList;
import java.util.List;

/**
 * Skycoin wallet implementation
 */
public class Wallet {
    private String id;
    private String label;
    private List<WalletEntry> entries;
    
    public Wallet(String id, String label) {
        this.id = id;
        this.label = label;
        this.entries = new ArrayList<>();
        
        // Generate the first entry for the wallet
        generateFirstEntry();
    }
    
    private void generateFirstEntry() {
        // Generate a deterministic seed based on wallet ID and label
        byte[] seed = (id + label + "0").getBytes();
        
        // Generate private key from seed
        byte[] privateKey = HashUtils.sha256(seed);
        
        // Generate public key from private key (simplified - in reality this would involve elliptic curve math)
        byte[] publicKey = HashUtils.sha256(privateKey);
        
        // Generate address from public key using Skycoin address algorithm
        String address = generateAddressFromPublicKey(publicKey);
        
        // Create the first wallet entry
        WalletEntry entry = new WalletEntry(address, publicKey, privateKey);
        entries.add(entry);
    }
    
    /**
     * Generates an address from a public key using the Skycoin address algorithm
     * 
     * @param publicKey The public key to generate the address from
     * @return The generated address
     */
    private String generateAddressFromPublicKey(byte[] publicKey) {
        try {
            // Step 1: Apply SHA-256 to the public key
            byte[] sha256Hash = HashUtils.sha256(publicKey);
            
            // Step 2: Apply RIPEMD-160 to the SHA-256 hash
            byte[] ripemd160Hash = RipeMD160.hash(sha256Hash);
            
            // Step 3: Add version byte (0x00 for mainnet addresses)
            byte[] versionPrefixed = new byte[ripemd160Hash.length + 1];
            versionPrefixed[0] = 0x00; // Mainnet version byte
            System.arraycopy(ripemd160Hash, 0, versionPrefixed, 1, ripemd160Hash.length);
            
            // Step 4: Calculate checksum (first 4 bytes of double SHA-256)
            byte[] checksum = ChecksumUtils.calculateChecksum(versionPrefixed);
            
            // Step 5: Combine version + ripemd160 + checksum
            byte[] addressBytes = new byte[versionPrefixed.length + checksum.length];
            System.arraycopy(versionPrefixed, 0, addressBytes, 0, versionPrefixed.length);
            System.arraycopy(checksum, 0, addressBytes, versionPrefixed.length, checksum.length);
            
            // Step 6: Base58 encode the result
            return Base58.encode(addressBytes);
        } catch (Exception e) {
            throw new RuntimeException("Address generation failed", e);
        }
    }
    
    /**
     * Generates new addresses for the wallet
     * 
     * @param count The number of addresses to generate
     * @return A list of generated wallet entries
     */
    public List<WalletEntry> generateAddresses(int count) {
        List<WalletEntry> newEntries = new ArrayList<>();
        
        for (int i = 0; i < count; i++) {
            // Generate a deterministic seed based on wallet ID, label and index
            byte[] seed = (id + label + String.valueOf(entries.size() + i)).getBytes();
            
            // Generate private key from seed
            byte[] privateKey = HashUtils.sha256(seed);
            
            // Generate public key from private key (simplified)
            byte[] publicKey = HashUtils.sha256(privateKey);
            
            // Generate address from public key using Skycoin address algorithm
            String address = generateAddressFromPublicKey(publicKey);
            
            // Create the wallet entry
            WalletEntry entry = new WalletEntry(address, publicKey, privateKey);
            entries.add(entry);
            newEntries.add(entry);
        }
        
        return newEntries;
    }
    
    public String getId() {
        return id;
    }
    
    public String getLabel() {
        return label;
    }
    
    public List<WalletEntry> getEntries() {
        return new ArrayList<>(entries); // Return a copy to prevent external modification
    }
}