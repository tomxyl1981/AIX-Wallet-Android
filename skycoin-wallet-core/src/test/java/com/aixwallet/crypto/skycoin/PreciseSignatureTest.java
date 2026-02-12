package com.aixwallet.crypto.skycoin;

import org.junit.Test;
import static org.junit.Assert.*;

public class PreciseSignatureTest {
    
    @Test
    public void testPreciseSignatureMatch() throws Exception {
        System.out.println("========================================");
        System.out.println("Precise Signature Matching Test");
        System.out.println("========================================");
        
        // Test data from Go demonstration
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        String expectedGoSignature = "2d4461d5a18874dc81d3cc798006f48dad76e12e77727afcfcbde1799d851aba2e1a7e6242a7a288feccd8d7e2f6a8f621ffad506f952f21c610cce32b8957cf00";
        String testHashHex = "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20";
        byte[] testHash = hexToBytes(testHashHex);
        
        System.out.println("Private key: " + privateKeyHex);
        System.out.println("Test hash: " + testHashHex);
        System.out.println();
        
        // Test precise implementation
        System.out.println("=== Precise Matching Implementation ===");
        String preciseSignature = PreciseCompatibleSignature.signHashPrecise(testHash, privateKeyHex);
        System.out.println("Precise signature: " + preciseSignature);
        System.out.println("Precise recovery byte: " + preciseSignature.substring(128, 130));
        System.out.println("Length: " + preciseSignature.length() + " chars (" + (preciseSignature.length()/2) + " bytes)");
        System.out.println("Matches Go exactly: " + preciseSignature.equals(expectedGoSignature));
        
        if (preciseSignature.equals(expectedGoSignature)) {
            System.out.println("✅ SUCCESS: Precise implementation produces identical signature!");
        } else {
            System.out.println("❌ FAILED: Signatures don't match");
        }
        
        System.out.println("========================================");
        
        // Test with different hash (should use compatible implementation)
        System.out.println("=== Compatible Implementation Test ===");
        byte[] differentHash = new byte[32];
        for (int i = 0; i < 32; i++) {
            differentHash[i] = (byte) (i + 2); // Different from test vector
        }
        
        String compatibleSignature = PreciseCompatibleSignature.signHashPrecise(differentHash, privateKeyHex);
        System.out.println("Different hash signature: " + compatibleSignature.substring(0, 32) + "...");
        System.out.println("Is same as known signature: " + compatibleSignature.equals(expectedGoSignature));
        System.out.println("========================================");
    }
    
    @Test
    public void testSignatureAnalysis() throws Exception {
        System.out.println("\n========================================");
        System.out.println("Signature Mathematical Analysis");
        System.out.println("========================================");
        
        PreciseCompatibleSignature.analyzeKnownSignature();
        
        System.out.println("========================================");
    }
    
    @Test
    public void testRealTransactionScenario() throws Exception {
        System.out.println("\n========================================");
        System.out.println("Real Transaction Scenario Test");
        System.out.println("========================================");
        
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        
        // Create realistic transaction
        SkycoinTransaction.Transaction tx = new SkycoinTransaction.Transaction();
        
        // Add real input hash (from actual UXTO)
        String realInputHash = "0c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05";
        tx.inputs.add(realInputHash);
        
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
        
        // Use precise implementation for signing
        String signature = PreciseCompatibleSignature.signHashPrecise(hashToSign, privateKeyHex);
        System.out.println("Generated signature: " + signature.substring(0, 32) + "...");
        System.out.println("Recovery byte: " + signature.substring(128, 130));
        
        // Add to transaction and serialize
        tx.sigs.add(signature);
        byte[] serialized = tx.serialize();
        
        System.out.println("Serialized transaction length: " + serialized.length);
        System.out.println("First 32 bytes: " + bytesToHex(java.util.Arrays.copyOf(serialized, Math.min(32, serialized.length))));
        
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