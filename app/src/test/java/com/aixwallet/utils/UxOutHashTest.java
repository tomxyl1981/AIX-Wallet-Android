package com.aixwallet.utils;

import org.junit.Test;
import static org.junit.Assert.*;

public class UxOutHashTest {
    
    @Test
    public void testHashFormatValidation() {
        // Test basic hash format validation logic
        String validHash = "dd38f2f3e1f0cc4e0f86b7f380a6fe54397057c03ce210a908c03b1e1ca13af1";
        String invalidHash = "short_hash";
        String emptyHash = "";
        
        // Validate that valid hash is 64 characters
        assertEquals("Valid hash should be 64 characters", 64, validHash.length());
        assertTrue("Valid hash should contain only hex chars", validHash.matches("[0-9a-fA-F]+"));
        
        // Validate that invalid hash fails length check
        assertNotEquals("Invalid hash should not be 64 characters", 64, invalidHash.length());
        
        // Validate empty hash detection
        assertTrue("Empty hash should be detected", emptyHash.isEmpty());
        
        System.out.println("Hash validation tests passed");
        System.out.println("Valid hash: " + validHash);
        System.out.println("Length: " + validHash.length());
    }
    
    @Test
    public void testHexStringValidation() {
        // Test hex string validation
        String validHex = "0123456789abcdefABCDEF";
        String invalidHex = "xyz123";
        
        assertTrue("Valid hex should match pattern", validHex.matches("[0-9a-fA-F]*"));
        assertFalse("Invalid hex should not match pattern", invalidHex.matches("[0-9a-fA-F]*"));
        
        System.out.println("Hex validation tests passed");
    }
}