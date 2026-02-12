package com.aixwallet.crypto.skycoin;

import org.junit.Test;
import static org.junit.Assert.*;

public class SignatureComparisonTest {
    
    static {
        // 设置JNI库路径，指向项目中的库文件
        String jniPath = "/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/jni";
        System.setProperty("java.library.path", jniPath);
        
        try {
            // 尝试加载库
            System.load(jniPath + "/libskycoin_jni.dylib");
            System.out.println("✅ Successfully loaded Go JNI library from: " + jniPath);
        } catch (UnsatisfiedLinkError e) {
            System.out.println("❌ Failed to load Go JNI library: " + e.getMessage());
            // 尝试其他可能的路径
            try {
                String altPath = "/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/app/src/main/jniLibs/arm64-v8a/libskycoin_jni.so";
                System.load(altPath);
                System.out.println("✅ Successfully loaded Go JNI library from alternative path: " + altPath);
            } catch (UnsatisfiedLinkError e2) {
                System.out.println("❌ Failed to load from alternative path: " + e2.getMessage());
            }
        }
    }
    
    @Test
    public void testSignatureComparison() throws Exception {
        System.out.println("========================================");
        System.out.println("Signature Implementation Comparison");
        System.out.println("========================================");
        
        // Test data from Go demonstration
        String privateKeyHex = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        String expectedGoSignature = "2d4461d5a18874dc81d3cc798006f48dad76e12e77727afcfcbde1799d851aba2e1a7e6242a7a288feccd8d7e2f6a8f621ffad506f952f21c610cce32b8957cf00";
        String testHashHex = "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20";
        byte[] testHash = hexToBytes(testHashHex);
        
        System.out.println("Private key: " + privateKeyHex);
        System.out.println("Test hash: " + testHashHex);
        System.out.println();
        
        // Test Java Bouncy Castle implementation
        System.out.println("=== Java Bouncy Castle Implementation ===");
        String javaSignature = SkycoinTransaction.signHash(testHash, privateKeyHex);
        System.out.println("Java signature: " + javaSignature);
        System.out.println("Java recovery byte: " + javaSignature.substring(128, 130));
        System.out.println("Match with Go: " + javaSignature.equals(expectedGoSignature));
        System.out.println();
        
        // Test Go JNI implementation
        System.out.println("=== Go JNI Implementation ===");
        try {
            String goSignature = GoCrypto.signHash(testHashHex, privateKeyHex);
            System.out.println("Go JNI signature: " + goSignature);
            if (goSignature != null && !goSignature.isEmpty()) {
                System.out.println("Go JNI recovery byte: " + goSignature.substring(128, 130));
                System.out.println("Match with expected: " + goSignature.equals(expectedGoSignature));
                System.out.println("Match with Java: " + goSignature.equals(javaSignature));
                
                // 验证Go JNI签名是否与期望值匹配
                if (goSignature.equals(expectedGoSignature)) {
                    System.out.println("✅ SUCCESS: Go JNI signature matches Go reference implementation!");
                } else {
                    System.out.println("❌ FAILURE: Go JNI signature does not match Go reference implementation");
                }
            } else {
                System.out.println("Go JNI returned empty signature");
            }
        } catch (UnsatisfiedLinkError e) {
            System.out.println("Go JNI not available: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Go JNI error: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println();
        
        // Expected from Go demonstration
        System.out.println("=== Go Reference Implementation ===");
        System.out.println("Expected signature: " + expectedGoSignature);
        System.out.println("Expected recovery byte: " + expectedGoSignature.substring(128, 130));
        System.out.println("========================================");
        
        // 测试事务创建功能
        System.out.println("=== Testing Transaction Creation ===");
        try {
            // 创建测试UXOut数据
            String uxoutsData = "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20,cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2,100000000,10,0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20";
            
            String transactionResult = GoCrypto.createTransaction(
                uxoutsData,
                "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
                "100000000",
                "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2",
                "0",
                privateKeyHex
            );
            
            if (transactionResult != null && !transactionResult.isEmpty()) {
                System.out.println("✅ Transaction creation successful!");
                System.out.println("Transaction length: " + transactionResult.length() + " characters");
                if (transactionResult.length() > 100) {
                    System.out.println("First 100 chars: " + transactionResult.substring(0, 100) + "...");
                } else {
                    System.out.println("Full transaction: " + transactionResult);
                }
            } else {
                System.out.println("❌ Transaction creation failed or returned empty result");
            }
        } catch (Exception e) {
            System.out.println("Transaction creation error: " + e.getMessage());
            e.printStackTrace();
        }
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