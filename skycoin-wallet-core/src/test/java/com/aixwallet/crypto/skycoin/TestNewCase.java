package com.aixwallet.crypto.skycoin;

public class TestNewCase {
    static {
        System.load("/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/jni/libskycoin_serializer.dylib");
    }

    public static void main(String[] args) {
        System.out.println("=== 测试新用例 ===\n");

        // 地址
        String fromAddr = "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg";  // 发送方/找零
        String toAddr = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";     // 接收方
        
        System.out.println("=== 1. 地址解码测试 ===");
        
        // 解码发送方地址
        byte[] fromBytes = Base58.decode(fromAddr);
        StringBuilder fromHex = new StringBuilder();
        for (byte b : fromBytes) {
            fromHex.append(String.format("%02x", b & 0xff));
        }
        System.out.println("发送方: " + fromAddr);
        System.out.println("  Decoded (25): " + fromHex.toString());
        System.out.println("  First 21:     " + fromHex.toString().substring(0, 42));
        System.out.println("  Go 期望:      ae23ea8cb84a170d27e325b08363af3b8674530e0030a9a3b7");
        System.out.println("  匹配: " + fromHex.toString().substring(0, 42).equals("ae23ea8cb84a170d27e325b08363af3b8674530e0030a9a3b7") + "\n");
        
        // 解码接收方地址
        byte[] toBytes = Base58.decode(toAddr);
        StringBuilder toHex = new StringBuilder();
        for (byte b : toBytes) {
            toHex.append(String.format("%02x", b & 0xff));
        }
        System.out.println("接收方: " + toAddr);
        System.out.println("  Decoded (25): " + toHex.toString());
        System.out.println("  First 21:     " + toHex.toString().substring(0, 42));
        System.out.println("  Go 期望:      58886b0c0f529fdd41019ca39266056508a76b5c008dbca3b1");
        System.out.println("  匹配: " + toHex.toString().substring(0, 42).equals("58886b0c0f529fdd41019ca39266056508a76b5c008dbca3b1") + "\n");
        
        System.out.println("=== 2. Inputs 序列化测试 ===");
        
        String uxid = "b40a294ddf8c783b756ac2b75e79116b566854e9928383fed29d02e628956ca3";
        String cInputs = CSkycoinSerializer.serializeInputs(uxid);
        String expectedInputs = "01000000b40a294ddf8c783b756ac2b75e79116b566854e9928383fed29d02e628956ca3";
        
        System.out.println("Java Inputs: " + cInputs);
        System.out.println("Go Inputs:   " + expectedInputs);
        System.out.println("匹配: " + cInputs.equals(expectedInputs) + "\n");
        
        System.out.println("=== 3. 单个 Output 序列化测试 ===");
        
        // 接收方 output
        String cOutput1 = CSkycoinSerializer.serializeOutputs(toAddr, 10, 0);
        System.out.println("Output1 (接收方):");
        System.out.println("  Address: " + toAddr);
        System.out.println("  Coins: 10");
        System.out.println("  Java:   " + cOutput1);
        
        // 找零 output
        String cOutput2 = CSkycoinSerializer.serializeOutputs(fromAddr, 20, 0);
        System.out.println("Output2 (找零方):");
        System.out.println("  Address: " + fromAddr);
        System.out.println("  Coins: 20");
        System.out.println("  Java:   " + cOutput2);
        
        // Go 期望的完整 outputs (2个output)
        String expectedOutputs = "020000000058886b0c0f529fdd41019ca39266056508a76b5c0a00000000000000000000000000000000ae23ea8cb84a170d27e325b08363af3b8674530e14000000000000000000000000000000";
        System.out.println("\nGo 完整 Outputs: " + expectedOutputs);
        
        System.out.println("\n=== 4. InnerHash 测试 ===");
        String cInnerHash = CSkycoinSerializer.hashInner(expectedInputs, expectedOutputs);
        String expectedInnerHash = "92ae58fa82ce33cb9e68f7449363a2f0c5686f473942f7ce115aba4f095d0c31";
        System.out.println("Java InnerHash: " + cInnerHash);
        System.out.println("Go InnerHash:   " + expectedInnerHash);
        System.out.println("匹配: " + cInnerHash.equals(expectedInnerHash));
    }
}
