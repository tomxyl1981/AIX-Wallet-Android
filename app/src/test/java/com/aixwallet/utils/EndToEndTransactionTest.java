package com.aixwallet.utils;

import com.aixwallet.crypto.skycoin.SkycoinTransaction;

import org.junit.Test;
import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

public class EndToEndTransactionTest {
    
    @Test
    public void testCompleteTransactionFlow() throws Exception {
        System.out.println("========================================");
        System.out.println("End-to-End Transaction Flow Test");
        System.out.println("========================================");
        
        // 测试数据
        String privateKey = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        String fromAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        String toAddress = "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg";
        long amount = 100000000; // 100 AIX
        
        // 创建测试UXOut数据（模拟API返回）
        List<TransactionUtils.StandardUxOut> inputs = new ArrayList<>();
        
        // 使用与Go测试相同的UXOut哈希
        String testUxHash = "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20";
        TransactionUtils.StandardUxOut uxout = new TransactionUtils.StandardUxOut(
            testUxHash,
            fromAddress,
            200000000, // 200 AIX (足够支付100 AIX + fees)
            10,
            testUxHash  // 使用相同哈希作为源交易
        );
        inputs.add(uxout);
        
        System.out.println("=== Test Setup ===");
        System.out.println("From address: " + fromAddress);
        System.out.println("To address: " + toAddress);
        System.out.println("Amount: " + amount + " droplets");
        System.out.println("Input UXOut: " + testUxHash);
        System.out.println();
        
        // 验证输入数据
        System.out.println("=== Input Validation ===");
        TransactionUtils.StandardTransactionRequest request = 
            new TransactionUtils.StandardTransactionRequest(
                inputs, toAddress, amount, fromAddress, 0, privateKey
            );
        
        TransactionUtils.ValidationResult validation = request.validate();
        System.out.println("Validation result: " + (validation.isValid ? "PASS" : "FAIL"));
        if (!validation.isValid) {
            System.out.println("Validation errors: " + validation.getErrorMessage());
            fail("Input validation failed: " + validation.getErrorMessage());
        }
        System.out.println();
        
        // 创建交易
        System.out.println("=== Transaction Creation ===");
        TransactionUtils.StandardTransactionResponse response = 
            TransactionUtils.createStandardTransaction(request);
        
        System.out.println("Success: " + response.success);
        if (!response.success) {
            System.out.println("Error: " + response.errorMessage);
            fail("Transaction creation failed: " + response.errorMessage);
        }
        
        System.out.println("Raw transaction length: " + response.transactionLength);
        System.out.println("Transaction ID: " + response.transactionId);
        System.out.println("Signatures generated: " + response.signatures.size());
        
        // 验证交易一致性
        System.out.println();
        System.out.println("=== Consistency Validation ===");
        boolean consistent = TransactionUtils.validateTransactionConsistency(request, response);
        System.out.println("Consistency check: " + (consistent ? "PASS" : "FAIL"));
        
        if (!consistent) {
            fail("Transaction consistency validation failed");
        }
        
        // 详细分析结果
        System.out.println();
        System.out.println("=== Detailed Analysis ===");
        if (response.rawTransaction != null && response.transactionLength > 0) {
            System.out.println("✅ Raw transaction generated successfully");
            
            // 分析交易结构
            String rawTx = response.rawTransaction;
            System.out.println("First 50 chars: " + rawTx.substring(0, Math.min(50, rawTx.length())));
            
            // 检查是否包含预期的签名标记
            if (response.signatures.size() > 0) {
                System.out.println("✅ Signatures generated:");
                for (int i = 0; i < response.signatures.size(); i++) {
                    String sig = response.signatures.get(i);
                    System.out.println("  [" + i + "] Length: " + sig.length() + " chars");
                    if (sig.length() >= 130) {
                        System.out.println("      Recovery byte: " + sig.substring(128, 130));
                    }
                }
            } else {
                System.out.println("⚠️  No signatures found in response");
            }
            
        } else {
            System.out.println("❌ No raw transaction generated");
            fail("No raw transaction was generated");
        }
        
        System.out.println();
        System.out.println("========================================");
        System.out.println("✅ End-to-End Test Completed Successfully!");
        System.out.println("========================================");
    }
    
    @Test
    public void testValidationErrorHandling() throws Exception {
        System.out.println("========================================");
        System.out.println("Validation Error Handling Test");
        System.out.println("========================================");
        
        // 测试各种验证错误情况
        String privateKey = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";
        
        // 测试1: 空输入
        System.out.println("=== Test 1: Empty Inputs ===");
        TransactionUtils.StandardTransactionRequest request1 = 
            new TransactionUtils.StandardTransactionRequest(
                new ArrayList<>(), // 空输入
                "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
                100000000,
                "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2",
                0,
                privateKey
            );
        
        TransactionUtils.ValidationResult result1 = request1.validate();
        System.out.println("Empty inputs validation: " + (result1.isValid ? "PASS" : "FAIL"));
        System.out.println("Errors: " + result1.getErrorMessage());
        assertFalse("Should fail validation with empty inputs", result1.isValid);
        
        // 测试2: 资金不足
        System.out.println();
        System.out.println("=== Test 2: Insufficient Funds ===");
        List<TransactionUtils.StandardUxOut> inputs2 = new ArrayList<>();
        inputs2.add(new TransactionUtils.StandardUxOut(
            "test_hash",
            "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2",
            50000000, // 50 AIX
            10,
            "test_src"
        ));
        
        TransactionUtils.StandardTransactionRequest request2 = 
            new TransactionUtils.StandardTransactionRequest(
                inputs2,
                "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
                100000000, // 100 AIX (超过可用资金)
                "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2",
                0,
                privateKey
            );
        
        TransactionUtils.ValidationResult result2 = request2.validate();
        System.out.println("Insufficient funds validation: " + (result2.isValid ? "PASS" : "FAIL"));
        System.out.println("Errors: " + result2.getErrorMessage());
        assertFalse("Should fail validation with insufficient funds", result2.isValid);
        
        System.out.println();
        System.out.println("========================================");
        System.out.println("✅ Validation Error Handling Test Passed!");
        System.out.println("========================================");
    }
}