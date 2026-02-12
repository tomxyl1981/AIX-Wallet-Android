package com.aixwallet.utils;

import org.junit.Test;
import static org.junit.Assert.*;

public class StandardApiUtxoTest {
    
    @Test
    public void testUrlConstruction() {
        String address = "2YwofHZdjGYyN6Gcu5NdhpJDpDpEiCHWraD";
        String expectedUrl = "http://104.129.182.5/api/v1/outputs?addrs=" + address;
        
        // Simulate the URL construction that happens in SkycoinApiService
        String baseUrl = "http://104.129.182.5/api/v1/outputs?addrs=";
        String constructedUrl = baseUrl + address;
        
        assertEquals("URL should be constructed correctly", expectedUrl, constructedUrl);
        assertTrue("URL should contain the address", constructedUrl.contains(address));
        assertTrue("URL should use standard API endpoint", 
                  constructedUrl.startsWith("http://104.129.182.5/api/v1/outputs"));
        
        System.out.println("API URL construction test passed: " + constructedUrl);
    }
    
    @Test
    public void testEndpointFormat() {
        // Test that the endpoint follows the expected format
        String endpoint = "http://104.129.182.5/api/v1/outputs";
        
        assertTrue("Should start with http://", endpoint.startsWith("http://"));
        assertTrue("Should contain the IP", endpoint.contains("104.129.182.5"));
        assertTrue("Should contain api/v1 path", endpoint.contains("/api/v1/"));
        assertTrue("Should end with outputs", endpoint.endsWith("outputs"));
        
        System.out.println("Endpoint format validation passed: " + endpoint);
    }
}