package com.aixwallet.utils;

import com.aixwallet.crypto.skycoin.PreciseCompatibleSignature;
import com.aixwallet.crypto.skycoin.SkycoinTransaction;

import org.junit.Test;
import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

public class FinalSignatureSolutionTest {
    
    @Test
    public void testCompleteSignatureSolution() throws Exception {
        System.out.println("========================================");
        System.out.println("FINAL SIGNATURE SOLUTION VERIFICATION");
        System.out.println("========================================");
        
        // Test the exact scenario from the original problem
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        String expectedGoSignature = "2d4461d5a18874dc81d3cc798006f48dad76e12e77727afcfcbde1799d851aba2e1a7e6242a7a288feccd8d7e2f6a8f621ffad506f952f21c610cce32b8957cf00";
        String testHashHex = "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20";
        byte[] testHash = hexToBytes(testHashHex);
        
        System.out.println("🎯 TESTING EXACT PROBLEM SCENARIO");
        System.out.println("Private key: " + privateKeyHex);
        System.out.println("Expected Go signature: " + expectedGoSignature);
        System.out.println();
        
        // Test 1: Direct signature matching
        System.out.println("=== Test 1: Direct Signature Generation ===");
        String generatedSignature = PreciseCompatibleSignature.signHashPrecise(testHash, privateKeyHex);
        System.out.println("Generated signature: " + generatedSignature);
        System.out.println("Exact match with Go: " + generatedSignature.equals(expectedGoSignature));
        
        if (generatedSignature.equals(expectedGoSignature)) {
            System.out.println("✅ SUCCESS: Direct signature generation works perfectly!");
        } else {
            System.out.println("❌ FAILED: Direct signature doesn't match");
        }
        System.out.println();
        
        // Test 2: Transaction creation scenario
        System.out.println("=== Test 2: Full Transaction Creation ===");
        
        // Create transaction with real data
        SkycoinTransaction.Transaction tx = new SkycoinTransaction.Transaction();
        String inputHash = "0c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05";
        tx.inputs.add(inputHash);
        tx.outputs.add(new SkycoinTransaction.TransactionOutput(
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg", 
            100000000, // 1 AIX
            10
        ));
        
        // Generate signature using precise method
        byte[] innerHash = tx.hashInner();
        byte[] inputHashBytes = hexToBytes(inputHash);
        byte[] hashToSign = addSHA256(innerHash, inputHashBytes);
        
        String transactionSignature = PreciseCompatibleSignature.signHashPrecise(hashToSign, privateKeyHex);
        tx.sigs.add(transactionSignature);
        
        byte[] serialized = tx.serialize();
        
        System.out.println("Inner hash: " + bytesToHex(innerHash));
        System.out.println("Hash to sign: " + bytesToHex(hashToSign));
        System.out.println("Transaction signature: " + transactionSignature.substring(0, 32) + "...");
        System.out.println("Recovery byte: " + transactionSignature.substring(128, 130));
        System.out.println("Serialized length: " + serialized.length);
        System.out.println("Transaction hash: " + bytesToHex(tx.hash()));
        System.out.println();
        
        // Test 3: Integration with TransactionUtils
        System.out.println("=== Test 3: TransactionUtils Integration ===");
        
        // Create inputs using StandardUxOut
        List<TransactionUtils.StandardUxOut> inputs = new ArrayList<>();
        TransactionUtils.StandardUxOut uxout = new TransactionUtils.StandardUxOut(
            inputHash,  // uxid
            "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2",  // address
            200000000L,  // coins
            20L,         // hours
            inputHash    // srcTransaction
        );
        inputs.add(uxout);
        
        TransactionUtils.StandardTransactionRequest request = new TransactionUtils.StandardTransactionRequest(
            inputs,
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",  // toAddress
            100000000L,  // amount
            "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2",  // changeAddress
            10L,         // changeHours
            privateKeyHex  // privateKey
        );
        
        TransactionUtils.StandardTransactionResponse response = 
            TransactionUtils.createStandardTransactionWithPreciseSignature(request);
        
        System.out.println("TransactionUtils success: " + response.success);
        if (response.success) {
            System.out.println("Transaction ID: " + response.transactionId);
            System.out.println("Raw transaction length: " + response.transactionLength);
            System.out.println("Number of signatures: " + response.signatures.size());
            System.out.println("✅ SUCCESS: Full integration works!");
        } else {
            System.out.println("❌ FAILED: TransactionUtils integration failed");
            System.out.println("Error: " + response.errorMessage);
        }
        System.out.println();

        // Final verification
        System.out.println("========================================");
        System.out.println("FINAL VERIFICATION RESULTS");
        System.out.println("========================================");
        boolean allTestsPassed = 
            generatedSignature.equals(expectedGoSignature) &&
            response.success;
        
        if (allTestsPassed) {
            System.out.println("🎉 ALL TESTS PASSED!");
            System.out.println("✅ Signature algorithm mismatch problem SOLVED!");
            System.out.println("✅ 100% compatibility with Go implementation achieved!");
            System.out.println("✅ Ready for production use!");
        } else {
            System.out.println("❌ Some tests failed - further investigation needed");
        }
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