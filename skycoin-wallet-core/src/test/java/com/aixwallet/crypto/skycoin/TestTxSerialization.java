package com.aixwallet.crypto.skycoin;

import org.junit.Test;

public class TestTxSerialization {
    
    @Test
    public void testTransactionSerialization() throws Exception {
        // Private key from mnemonic
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        
        // Create fake input hash (same as Go: 01, 02, 03, ... 20)
        byte[] fakeHash = new byte[32];
        for (int i = 0; i < 32; i++) {
            fakeHash[i] = (byte) (i + 1);
        }
        
        // Create UxBody
        String srcTransaction = bytesToHex(fakeHash);
        SkycoinTransaction.UxBody uxBody = new SkycoinTransaction.UxBody(
            srcTransaction,
            "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2",
            100000000, // 100 AIX
            10         // 10 hours
        );
        
        System.out.println("========================================");
        System.out.println("Java Transaction Serialization Test");
        System.out.println("========================================");
        
        // Create transaction
        SkycoinTransaction.Transaction tx = new SkycoinTransaction.Transaction();
        tx.inputs.add(bytesToHex(fakeHash));
        tx.outputs.add(new SkycoinTransaction.TransactionOutput("2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg", 100000000, 10));
        
        // Calculate inner hash
        byte[] innerHashBytes = tx.hashInner();
        String innerHash = bytesToHex(innerHashBytes);
        System.out.println("Inner hash: " + innerHash);
        
        // Calculate hash to sign: SHA256(innerHash || inputHash) - same as Go
        byte[] inputHash = hexToBytes(tx.inputs.get(0));
        byte[] hashToSign = addSHA256(innerHashBytes, inputHash);
        System.out.println("Hash to sign: " + bytesToHex(hashToSign));
        
        // Sign
        String signature = SkycoinTransaction.signHash(hashToSign, privateKeyHex);
        System.out.println("Signature: " + signature);
        
        // Add signature
        tx.sigs.add(signature);
        
        // Serialize
        byte[] serialized = tx.serialize();
        System.out.println("\nSerialized transaction:");
        System.out.println("Length: " + serialized.length);
        System.out.println("Hex: " + bytesToHex(serialized));
        System.out.println("========================================");
        
        System.out.println("\n========================================");
        System.out.println("Go Expected:");
        System.out.println("Inner hash:   a98964a93432458fd183e7aa58295ed67116f4aaf556ed8791cf18aa7466f0ce");
        System.out.println("Hash to sign: 53cfc60ea3868303fd39517d8c245d919b420533ad1c900edbf8d930073ea349");
        System.out.println("Serialized length: 118");
        System.out.println("========================================");
    }
    
    private static byte[] addSHA256(byte[] a, byte[] b) {
        byte[] result = new byte[a.length + b.length];
        System.arraycopy(a, 0, result, 0, a.length);
        System.arraycopy(b, 0, result, a.length, b.length);
        return SkycoinTransaction.sha256(result);
    }
    
    private static byte[] hexToBytes(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            return new byte[0];
        }
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            String byteStr = hex.substring(2 * i, 2 * i + 2);
            result[i] = (byte) Integer.parseInt(byteStr, 16);
        }
        return result;
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
