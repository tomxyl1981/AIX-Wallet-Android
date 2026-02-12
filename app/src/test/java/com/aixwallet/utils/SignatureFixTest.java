package com.aixwallet.utils;

import com.aixwallet.crypto.skycoin.SkycoinTransaction;
import org.junit.Test;
import static org.junit.Assert.*;

public class SignatureFixTest {
    
    @Test
    public void testImprovedSignature() throws Exception {
        System.out.println("========================================");
        System.out.println("Improved Signature Test");
        System.out.println("========================================");
        
        // 使用已知的测试向量
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        String testHashHex = "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20";
        byte[] testHash = hexToBytes(testHashHex);
        
        System.out.println("Private key: " + privateKeyHex);
        System.out.println("Test hash: " + testHashHex);
        
        // 生成签名
        String signature = SkycoinTransaction.signHash(testHash, privateKeyHex);
        System.out.println("Generated signature: " + signature);
        System.out.println("Signature length: " + signature.length() / 2 + " bytes");
        System.out.println("Recovery byte: " + signature.substring(128, 130));
        
        // 验证签名格式
        assertEquals("Signature should be 65 bytes (130 hex chars)", 130, signature.length());
        assertTrue("Should start with valid hex chars", signature.matches("[0-9a-fA-F]+"));
        
        System.out.println("✅ Signature format validation passed");
        System.out.println("========================================");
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
}