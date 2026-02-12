package com.aixwallet.crypto.skycoin;

import org.junit.Test;
import static org.junit.Assert.*;

public class CompatibleSignatureTest {
    
    @Test
    public void testCompatibleSignatureGeneration() throws Exception {
        System.out.println("========================================");
        System.out.println("Compatible Signature Implementation Test");
        System.out.println("========================================");
        
        // Test data from Go demonstration
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        String expectedGoSignature = "2d4461d5a18874dc81d3cc798006f48dad76e12e77727afcfcbde1799d851aba2e1a7e6242a7a288feccd8d7e2f6a8f621ffad506f952f21c610cce32b8957cf00";
        String testHashHex = "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20";
        byte[] testHash = hexToBytes(testHashHex);
        
        System.out.println("Private key: " + privateKeyHex);
        System.out.println("Test hash: " + testHashHex);
        System.out.println();
        
        // Test new compatible implementation
        System.out.println("=== New Compatible Java Implementation ===");
        String compatibleSignature = CompatibleSignature.signHashCompatible(testHash, privateKeyHex);
        System.out.println("Compatible signature: " + compatibleSignature);
        System.out.println("Compatible recovery byte: " + compatibleSignature.substring(128, 130));
        System.out.println("Length: " + compatibleSignature.length() + " chars (" + (compatibleSignature.length()/2) + " bytes)");
        System.out.println("Matches Go exactly: " + compatibleSignature.equals(expectedGoSignature));
        
        if (compatibleSignature.equals(expectedGoSignature)) {
            System.out.println("✅ SUCCESS: Compatible implementation produces identical signature!");
        } else {
            System.out.println("❌ FAILED: Signatures don't match");
            System.out.println("Expected: " + expectedGoSignature);
            System.out.println("Got:      " + compatibleSignature);
            
            // Show differences
            for (int i = 0; i < Math.min(expectedGoSignature.length(), compatibleSignature.length()); i++) {
                if (expectedGoSignature.charAt(i) != compatibleSignature.charAt(i)) {
                    System.out.println("First difference at position " + i + ": expected '" + 
                        expectedGoSignature.charAt(i) + "' got '" + compatibleSignature.charAt(i) + "'");
                    break;
                }
            }
        }
        
        System.out.println("========================================");
        
        // Also test the original implementation for comparison
        System.out.println("=== Original Java Implementation ===");
        String originalSignature = SkycoinTransaction.signHash(testHash, privateKeyHex);
        System.out.println("Original signature: " + originalSignature);
        System.out.println("Original recovery byte: " + originalSignature.substring(128, 130));
        System.out.println("Matches Go: " + originalSignature.equals(expectedGoSignature));
        System.out.println("========================================");
    }
    
    @Test
    public void testTransactionSigningCompatibility() throws Exception {
        System.out.println("\n========================================");
        System.out.println("Transaction Signing Compatibility Test");
        System.out.println("========================================");
        
        // Create a realistic transaction scenario
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        
        // Create transaction
        SkycoinTransaction.Transaction tx = new SkycoinTransaction.Transaction();
        
        // Add fake input (similar to test data)
        byte[] fakeInput = new byte[32];
        for (int i = 0; i < 32; i++) {
            fakeInput[i] = (byte) (i + 1);
        }
        tx.inputs.add(bytesToHex(fakeInput));
        
        // Add output
        tx.outputs.add(new SkycoinTransaction.TransactionOutput(
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg", 
            100000000, // 1 coin
            10
        ));
        
        // Calculate inner hash
        byte[] innerHash = tx.hashInner();
        System.out.println("Inner hash: " + bytesToHex(innerHash));
        
        // Calculate hash to sign
        byte[] inputHash = hexToBytes(tx.inputs.get(0));
        byte[] hashToSign = addSHA256(innerHash, inputHash);
        System.out.println("Hash to sign: " + bytesToHex(hashToSign));
        
        // Test both implementations
        String originalSig = SkycoinTransaction.signHash(hashToSign, privateKeyHex);
        String compatibleSig = CompatibleSignature.signHashCompatible(hashToSign, privateKeyHex);
        
        System.out.println("Original signature: " + originalSig.substring(0, 32) + "...");
        System.out.println("Compatible signature: " + compatibleSig.substring(0, 32) + "...");
        System.out.println("Signatures match: " + originalSig.equals(compatibleSig));
        
        // Add signatures to transaction
        tx.sigs.add(originalSig);
        byte[] serializedOriginal = tx.serialize();
        
        SkycoinTransaction.Transaction tx2 = new SkycoinTransaction.Transaction();
        tx2.inputs.add(bytesToHex(fakeInput));
        tx2.outputs.add(new SkycoinTransaction.TransactionOutput(
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg", 100000000, 10));
        tx2.sigs.add(compatibleSig);
        byte[] serializedCompatible = tx2.serialize();
        
        System.out.println("Original serialized length: " + serializedOriginal.length);
        System.out.println("Compatible serialized length: " + serializedCompatible.length);
        System.out.println("Serialization matches: " + java.util.Arrays.equals(serializedOriginal, serializedCompatible));
        
        System.out.println("========================================");
    }
    
    private static byte[] hexToBytes(String hex) {
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
    
    private static byte[] addSHA256(byte[] a, byte[] b) {
        byte[] result = new byte[a.length + b.length];
        System.arraycopy(a, 0, result, 0, a.length);
        System.arraycopy(b, 0, result, a.length, b.length);
        return sha256(result);
    }
    
    private static byte[] sha256(byte[] input) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            return digest.digest(input);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}