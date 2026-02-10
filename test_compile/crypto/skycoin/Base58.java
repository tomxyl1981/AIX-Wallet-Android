package com.aixwallet.crypto.skycoin;

import java.math.BigInteger;

/**
 * Base58 encoding/decoding for Skycoin addresses
 * Based on the Bitcoin-style Base58 encoding used in Skycoin
 */
public class Base58 {
    
    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);
    
    /**
     * Encodes the given bytes to Base58 string
     * 
     * @param input The input bytes to encode
     * @return The Base58 encoded string
     */
    public static String encode(byte[] input) {
        if (input == null || input.length == 0) {
            return "";
        }
        
        // Count leading zeros
        int zeros = 0;
        while (zeros < input.length && input[zeros] == 0) {
            ++zeros;
        }
        
        // Convert to BigInteger for calculations
        byte[] inputCopy = input.clone();
        BigInteger bi = new BigInteger(1, inputCopy); // Positive signum
        
        StringBuilder buffer = new StringBuilder();
        
        // Encode the main part
        while (bi.compareTo(BASE) >= 0) {
            BigInteger[] result = bi.divideAndRemainder(BASE);
            bi = result[0];
            int remainder = result[1].intValue();
            buffer.append(ALPHABET.charAt(remainder));
        }
        buffer.append(ALPHABET.charAt(bi.intValue()));
        
        // Reverse the buffer
        buffer.reverse();
        
        // Add leading zeros (represented by '1' in Base58)
        for (int i = 0; i < zeros; i++) {
            buffer.insert(0, ALPHABET.charAt(0));
        }
        
        return buffer.toString();
    }
    
    /**
     * Decodes the given Base58 string to bytes
     * 
     * @param input The Base58 string to decode
     * @return The decoded bytes
     */
    public static byte[] decode(String input) {
        if (input == null || input.isEmpty()) {
            return new byte[0];
        }
        
        BigInteger bi = BigInteger.ZERO;
        
        // Process each character
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            int digit = ALPHABET.indexOf(c);
            if (digit < 0) {
                throw new IllegalArgumentException("Invalid character in Base58 string: " + c);
            }
            bi = bi.multiply(BASE).add(BigInteger.valueOf(digit));
        }
        
        // Convert to byte array
        byte[] bytes = bi.toByteArray();
        
        // Handle leading zeros (represented by '1' in Base58)
        int leadingZeros = 0;
        for (char c : input.toCharArray()) {
            if (c == ALPHABET.charAt(0)) {
                leadingZeros++;
            } else {
                break;
            }
        }
        
        if (leadingZeros > 0) {
            byte[] result = new byte[bytes.length + leadingZeros];
            System.arraycopy(bytes, 0, result, leadingZeros, bytes.length);
            return result;
        }
        
        return bytes;
    }
}