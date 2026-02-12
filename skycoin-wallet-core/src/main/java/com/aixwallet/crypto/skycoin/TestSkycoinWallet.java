package com.aixwallet.crypto.skycoin;

import com.aixwallet.crypto.skycoin.SkycoinWallet;

public class TestSkycoinWallet {
    public static void main(String[] args) {
        String mnemonic = "loop cross filter useless learn rail cheap annual dinosaur absurd friend thought";
        
        System.out.println("==============================================");
        System.out.println("  Mnemonic -> Address Test");
        System.out.println("==============================================");
        System.out.println();
        System.out.println("Mnemonic: " + mnemonic);
        System.out.println();
        
        SkycoinWallet wallet = SkycoinWallet.fromMnemonic(mnemonic);
        
        System.out.println("Generated Key Pair:");
        System.out.println("  Public Key: " + wallet.getPublicKey());
        System.out.println("  Secret Key: " + wallet.getPrivateKey());
        System.out.println();
        
        System.out.println("Generated Address: " + wallet.getAddress());
        System.out.println();
        
        String expectedAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        System.out.println("Expected Address:  " + expectedAddress);
        System.out.println();
        System.out.println("==============================================");
        if (wallet.getAddress().equals(expectedAddress)) {
            System.out.println("  ✓ MATCH! Addresses are identical.");
        } else {
            System.out.println("  ✗ No match");
        }
        System.out.println("==============================================");
    }
}