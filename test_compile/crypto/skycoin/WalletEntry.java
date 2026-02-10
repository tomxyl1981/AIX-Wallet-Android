package com.aixwallet.crypto.skycoin;

import java.security.PublicKey;

/**
 * Represents a wallet entry with address, public key, and private key
 */
public class WalletEntry {
    private String address;
    private byte[] publicKeyBytes;
    private byte[] privateKeyBytes;

    public WalletEntry(String address, byte[] publicKey, byte[] privateKey) {
        this.address = address;
        this.publicKeyBytes = publicKey != null ? publicKey.clone() : null;
        this.privateKeyBytes = privateKey != null ? privateKey.clone() : null;
    }
    
    public String getAddress() {
        return address;
    }
    
    public PublicKey getPublicKey() {
        // For now, return null as we don't have a direct way to convert bytes to PublicKey object
        // In a real implementation, this would properly construct a PublicKey object
        return null;
    }
    
    public byte[] getPublicKeyBytes() {
        return publicKeyBytes != null ? publicKeyBytes.clone() : null;
    }
    
    public byte[] getPrivateKeyBytes() {
        return privateKeyBytes != null ? privateKeyBytes.clone() : null;
    }
    
    public void setAddress(String address) {
        this.address = address;
    }
    
    public void setPublicKeyBytes(byte[] publicKey) {
        this.publicKeyBytes = publicKey != null ? publicKey.clone() : null;
    }
    
    public void setPrivateKeyBytes(byte[] privateKey) {
        this.privateKeyBytes = privateKey != null ? privateKey.clone() : null;
    }
}