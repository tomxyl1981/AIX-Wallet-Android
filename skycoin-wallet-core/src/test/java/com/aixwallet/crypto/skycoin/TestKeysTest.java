package com.aixwallet.crypto.skycoin;

import org.junit.Test;
import java.math.BigInteger;

public class TestKeysTest {
    
    @Test
    public void testKeyGeneration() throws Exception {
        String mnemonic = "loop cross filter useless learn rail cheap annual dinosaur absurd friend thought";
        byte[] seed = mnemonic.getBytes();
        
        System.out.println("========================================");
        System.out.println("Mnemonic: " + mnemonic);
        System.out.println("Seed (hex): " + bytesToHex(seed));
        System.out.println("========================================");
        
        // Use SkycoinWallet to generate first key
        SkycoinWallet wallet = SkycoinWallet.fromMnemonic(mnemonic);
        System.out.println("\n[0] Private key: " + wallet.getPrivateKey());
        System.out.println("[0] Public key: " + wallet.getPublicKey());
        System.out.println("[0] Address: " + wallet.getAddress());
        
        System.out.println("\n========================================");
        System.out.println("Go expected:");
        System.out.println("Private key: af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229");
        System.out.println("Address:    cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2");
        System.out.println("========================================");
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
