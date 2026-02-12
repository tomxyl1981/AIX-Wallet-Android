package com.aixwallet.crypto.skycoin;

import org.junit.Test;
import java.math.BigInteger;

public class TestSignTest {
    
    @Test
    public void testSignature() throws Exception {
        // Private key from mnemonic
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        
        // Fixed test hash (same as Go)
        byte[] testHash = new byte[] {
            0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
            0x09, 0x0a, 0x0b, 0x0c, 0x0d, 0x0e, 0x0f, 0x10,
            0x11, 0x12, 0x13, 0x14, 0x15, 0x16, 0x17, 0x18,
            0x19, 0x1a, 0x1b, 0x1c, 0x1d, 0x1e, 0x1f, 0x20,
        };
        
        System.out.println("========================================");
        System.out.println("Java Signature Test");
        System.out.println("========================================");
        System.out.println("Private key: " + privateKeyHex);
        System.out.println("Test hash: " + bytesToHex(testHash));
        
        // Use SkycoinTransaction.signHash
        String signature = SkycoinTransaction.signHash(testHash, privateKeyHex);
        System.out.println("Signature: " + signature);
        System.out.println("Signature length: " + signature.length() / 2);
        System.out.println("Recovery byte: " + signature.substring(128, 130));
        System.out.println("========================================");
        
        System.out.println("\n========================================");
        System.out.println("Go Expected:");
        System.out.println("Signature: 2d4461d5a18874dc81d3cc798006f48dad76e12e77727afcfcbde1799d851aba2e1a7e6242a7a288feccd8d7e2f6a8f621ffad506f952f21c610cce32b8957cf00");
        System.out.println("Recovery byte: 00");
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
