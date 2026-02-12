package com.aixwallet.utils;

import org.junit.Test;
import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

public class UxOutIdFixTest {
    
    @Test
    public void testUxOutIdValidation() {
        // 测试正常的UXOut ID
        List<TransactionUtils.StandardUxOut> inputs = new ArrayList<>();
        inputs.add(new TransactionUtils.StandardUxOut(
            "valid_uxid_hash_1234567890abcdef",  // 有效的UXOut ID
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
            1000000,
            10,
            "abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234"
        ));
        
        TransactionUtils.StandardTransactionRequest request = new TransactionUtils.StandardTransactionRequest(
            inputs,
            "2YwofHZdjGYyN6Gcu5NdhpJDpDpEiCHWraD",
            500000,
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
            0,
            "test_private_key_1234567890abcdef1234567890abcdef1234567890abcdef1234567890ab"
        );
        
        TransactionUtils.ValidationResult result = request.validate();
        assertTrue("Validation should pass with valid UXOut ID", result.isValid);
        assertEquals("Should have no errors", 0, result.errors.size());
    }
    
    @Test
    public void testEmptyUxOutIdValidation() {
        // 测试空的UXOut ID
        List<TransactionUtils.StandardUxOut> inputs = new ArrayList<>();
        inputs.add(new TransactionUtils.StandardUxOut(
            "",  // 空的UXOut ID
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
            1000000,
            10,
            "abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234"
        ));
        
        TransactionUtils.StandardTransactionRequest request = new TransactionUtils.StandardTransactionRequest(
            inputs,
            "2YwofHZdjGYyN6Gcu5NdhpJDpDpEiCHWraD",
            500000,
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
            0,
            "test_private_key_1234567890abcdef1234567890abcdef1234567890abcdef1234567890ab"
        );
        
        TransactionUtils.ValidationResult result = request.validate();
        assertFalse("Validation should fail with empty UXOut ID", result.isValid);
        assertEquals("Should have exactly one error", 1, result.errors.size());
        assertTrue("Error should mention UXOut ID is required", 
                  result.errors.get(0).contains("UXOut[0] ID is required"));
    }
    
    @Test
    public void testNullUxOutIdValidation() {
        // 测试null的UXOut ID
        List<TransactionUtils.StandardUxOut> inputs = new ArrayList<>();
        inputs.add(new TransactionUtils.StandardUxOut(
            null,  // null的UXOut ID
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
            1000000,
            10,
            "abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234abcd1234"
        ));
        
        TransactionUtils.StandardTransactionRequest request = new TransactionUtils.StandardTransactionRequest(
            inputs,
            "2YwofHZdjGYyN6Gcu5NdhpJDpDpEiCHWraD",
            500000,
            "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg",
            0,
            "test_private_key_1234567890abcdef1234567890abcdef1234567890abcdef1234567890ab"
        );
        
        TransactionUtils.ValidationResult result = request.validate();
        assertFalse("Validation should fail with null UXOut ID", result.isValid);
        assertEquals("Should have exactly one error", 1, result.errors.size());
        assertTrue("Error should mention UXOut ID is required", 
                  result.errors.get(0).contains("UXOut[0] ID is required"));
    }
}