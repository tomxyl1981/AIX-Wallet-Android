package com.aixwallet.crypto.skycoin;

import java.security.MessageDigest;

public class FullFlowTest2 {
    
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("完整流程: Go vs Java 对比测试 (修正版)");
        System.out.println("========================================\n");
        
        // ======== 步骤1: Base58解码 ========
        System.out.println("【步骤1】Base58解码");
        System.out.println("-------------------");
        
        String fromAddr = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        String toAddr = "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg";
        
        byte[] fromDecoded = Base58.decode(fromAddr);
        byte[] toDecoded = Base58.decode(toAddr);
        
        // 取21字节（不带checksum）
        byte[] from21 = new byte[21];
        byte[] to21 = new byte[21];
        System.arraycopy(fromDecoded, 0, from21, 0, 21);
        System.arraycopy(toDecoded, 0, to21, 0, 21);
        
        System.out.println("From 21字节: " + bytesToHex(from21));
        System.out.println("Go From:    58886b0c0f529fdd41019ca39266056508a76b5c00");
        System.out.println("匹配: " + bytesToHex(from21).equals("58886b0c0f529fdd41019ca39266056508a76b5c00"));
        
        System.out.println("\nTo 21字节: " + bytesToHex(to21));
        System.out.println("Go To:     00ae23ea8cb84a170d27e325b08363af3b8674530e00");
        System.out.println("匹配: " + bytesToHex(to21).equals("00ae23ea8cb84a170d27e325b08363af3b8674530e00"));
        
        // ======== 步骤2: Inner Hash计算 ========
        System.out.println("\n【步骤2】Inner Hash计算");
        System.out.println("-------------------");
        
        // Inputs: count(4) + hash(32)
        String uxHash = "0c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05";
        String inputsBytes = "01000000" + uxHash;
        System.out.println("Inputs: " + inputsBytes);
        
        // Outputs: count(4) + address(21) + coins(8) + hours(8)
        String coins = "00e876481700000000";  // 2000000
        String hours = "0100000000000000";   // 1
        String outputsBytes = "01000000" + bytesToHex(to21) + coins + hours;
        System.out.println("Outputs: " + outputsBytes);
        
        // Go期望
        String goOutputs = "0100000000ae23ea8cb84a170d27e325b08363af3b8674530e00e87648170000000000000000000000";
        System.out.println("Go Out:   " + goOutputs);
        System.out.println("匹配: " + outputsBytes.equals(goOutputs));
        
        // Combined
        String combined = inputsBytes + outputsBytes;
        String goCombined = "010000000c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e050100000000ae23ea8cb84a170d27e325b08363af3b8674530e00e87648170000000000000000000000";
        System.out.println("\nCombined: " + combined);
        System.out.println("Go Comb:   " + goCombined);
        System.out.println("匹配: " + combined.equals(goCombined));
        
        // Inner Hash = SHA256(combined)
        byte[] combinedBytes = hexToBytes(combined);
        byte[] innerHash = sha256(combinedBytes);
        String innerHashHex = bytesToHex(innerHash);
        System.out.println("\nInner Hash: " + innerHashHex);
        System.out.println("Go Inner:  1765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985");
        System.out.println("匹配: " + innerHashHex.equals("1765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985"));
        
        System.out.println("\n========================================");
    }
    
    static byte[] sha256(byte[] input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(input);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 failed", e);
        }
    }
    
    static byte[] hexToBytes(String hex) {
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }
    
    static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
