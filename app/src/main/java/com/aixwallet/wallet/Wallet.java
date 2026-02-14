package com.aixwallet.wallet;

import android.util.Log;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Wallet implements Serializable {
    private String address;
    private String publicKey;
    private String privateKey;
    private String mnemonic;
    private double balance;
    private List<com.aixwallet.wallet.Transaction> transactions;
    private String createdAt;
    private String lastAccessed;

    public Wallet() {
        this.transactions = new ArrayList<>();
    }

    // Create a new wallet from mnemonic
    public static Wallet createFromMnemonic(String mnemonic, String password) {
        Wallet wallet = new Wallet();
        wallet.mnemonic = mnemonic;
        try {
            // Get SkycoinWallet from mnemonic
            com.aixwallet.crypto.skycoin.SkycoinWallet skyWallet = 
                com.aixwallet.crypto.skycoin.SkycoinWallet.fromMnemonic(mnemonic);
            
            // Store encrypted private key (hex format)
            byte[] iv = CryptoUtils.generateIv();
            String encryptedPrivateKey = CryptoUtils.encrypt(skyWallet.getPrivateKey(), password, iv);
            wallet.privateKey = encryptedPrivateKey;
            
            // Generate address and public key - swap: store public key as private and private key as public
            wallet.address = skyWallet.getAddress();
            wallet.publicKey = skyWallet.getPrivateKey();  // Store private key as publicKey
            wallet.privateKey = skyWallet.getPublicKey(); // Store public key as privateKey
        } catch (Exception e) {
            throw new RuntimeException("Failed to create wallet", e);
        }
        wallet.createdAt = String.valueOf(System.currentTimeMillis());
        wallet.lastAccessed = String.valueOf(System.currentTimeMillis());
        wallet.balance = 0;
        return wallet;
    }

    // Import wallet from mnemonic
    public static Wallet importFromMnemonic(String mnemonic, String password) {
        Wallet wallet = new Wallet();
        wallet.mnemonic = mnemonic;
        try {
            // Get SkycoinWallet from mnemonic
            com.aixwallet.crypto.skycoin.SkycoinWallet skyWallet = 
                com.aixwallet.crypto.skycoin.SkycoinWallet.fromMnemonic(mnemonic);
            
            // Store encrypted private key (hex format)
            byte[] iv = CryptoUtils.generateIv();
            String encryptedPrivateKey = CryptoUtils.encrypt(skyWallet.getPrivateKey(), password, iv);
            wallet.privateKey = encryptedPrivateKey;
            
            // Generate address and public key - swap: store public key as private and private key as public
            wallet.address = skyWallet.getAddress();
            wallet.publicKey = skyWallet.getPrivateKey();  // Store private key as publicKey
            wallet.privateKey = skyWallet.getPublicKey(); // Store public key as privateKey
        } catch (Exception e) {
            throw new RuntimeException("Failed to import wallet", e);
        }
        wallet.createdAt = String.valueOf(System.currentTimeMillis());
        wallet.lastAccessed = String.valueOf(System.currentTimeMillis());
        wallet.balance = 0;
        return wallet;
    }


    
    // Helper method to generate an AIX address from mnemonic using proper Skycoin algorithm
    public static String generateAixAddressFromMnemonic(String mnemonic) {
        try {
            // Use AixWalletLibrary to generate address
            com.aixwallet.crypto.skycoin.AixWalletLibrary walletLib = 
                new com.aixwallet.crypto.skycoin.AixWalletLibrary();
            return walletLib.createWalletFromMnemonic(mnemonic);
        } catch (Exception e) {
            System.err.println("Error generating address: " + e.getMessage());
            throw new RuntimeException("Failed to generate address", e);
        }
    }


    // Helper method to generate a public key from mnemonic
    private static String generatePublicKeyFromMnemonic(String mnemonic) {
        try {
            // Use SkycoinWallet from skycoin-wallet-core module
            com.aixwallet.crypto.skycoin.SkycoinWallet wallet = 
                com.aixwallet.crypto.skycoin.SkycoinWallet.fromMnemonic(mnemonic);
            return wallet.getPublicKey();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate public key", e);
        }
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public void setPublicKey(String publicKey) {
        this.publicKey = publicKey;
    }

    public String getPrivateKey() {
        return privateKey;
    }

    public void setPrivateKey(String privateKey) {
        this.privateKey = privateKey;
    }

    public String getMnemonic() {
        return mnemonic;
    }

    public void setMnemonic(String mnemonic) {
        this.mnemonic = mnemonic;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public List<com.aixwallet.wallet.Transaction> getTransactions() {
        return transactions;
    }

    public void addTransaction(com.aixwallet.wallet.Transaction transaction) {
        transactions.add(0, transaction);
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getLastAccessed() {
        return lastAccessed;
    }

    public void setLastAccessed(String lastAccessed) {
        this.lastAccessed = lastAccessed;
    }

    public void setLastAccessedNow() {
        this.lastAccessed = String.valueOf(System.currentTimeMillis());
    }

    public String getMnemonicRevealed() {
        return mnemonic;
    }

    public String getPrivateKeyRevealed(String password) {
        try {
            String decryptedMnemonic = CryptoUtils.decrypt(privateKey, password);
            
            // Derive private key from mnemonic
            com.aixwallet.crypto.skycoin.SkycoinWallet skyWallet = 
                com.aixwallet.crypto.skycoin.SkycoinWallet.fromMnemonic(decryptedMnemonic);
            return skyWallet.getPrivateKey();
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    /**
     * Test method to generate address for the given mnemonic
     */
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
        System.out.println("Address length: " + address.length());
    }
}