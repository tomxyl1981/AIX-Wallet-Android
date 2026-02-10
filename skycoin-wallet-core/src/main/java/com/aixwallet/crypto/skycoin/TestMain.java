package com.aixwallet.crypto.skycoin;

public class TestMain {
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
        String expectedPubKey = "032bfe691b0446f2a6fbd3f931930e11a194f1d8a999ee7bb8c6ade74f459b05d0";
        String expectedSecKey = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        
        System.out.println("Expected Address:  " + expectedAddress);
        System.out.println("Expected PubKey:   " + expectedPubKey);
        System.out.println("Expected SecKey:   " + expectedSecKey);
        System.out.println();
        System.out.println("==============================================");
        System.out.println("Address Match: " + wallet.getAddress().equals(expectedAddress));
        System.out.println("PubKey Match: " + wallet.getPublicKey().equals(expectedPubKey));
        System.out.println("SecKey Match: " + wallet.getPrivateKey().equals(expectedSecKey));
        System.out.println("==============================================");
    }
}