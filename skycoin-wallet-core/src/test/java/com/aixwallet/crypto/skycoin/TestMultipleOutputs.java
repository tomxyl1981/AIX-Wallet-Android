package com.aixwallet.crypto.skycoin;

public class TestMultipleOutputs {
    static {
        System.load("/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/jni/libskycoin_serializer.dylib");
    }

    public static void main(String[] args) {
        System.out.println("=== 测试多个 Outputs (找零场景) ===\n");

        // 测试用例
        // 发送方: 2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg, Coins: 30
        // 接收方: cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2, Coins: 10
        // 找零方: 2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg, Coins: 20
        
        String toAddr = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";     // 接收方
        String changeAddr = "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg"; // 找零方
        
        String addresses = toAddr + "," + changeAddr;
        String coinsArr = "10,20";
        String hoursArr = "0,0";
        
        // Go 期望的输出
        String expectedOutputs = "020000000058886b0c0f529fdd41019ca39266056508a76b5c0a00000000000000000000000000000000ae23ea8cb84a170d27e325b08363af3b8674530e14000000000000000000000000000000";
        
        System.out.println("Test: serializeMultipleOutputs");
        System.out.println("  Addresses: " + addresses);
        System.out.println("  Coins: " + coinsArr);
        System.out.println("  Hours: " + hoursArr);
        
        String result = CSkycoinSerializer.serializeMultipleOutputs(addresses, coinsArr, hoursArr);
        
        System.out.println("\n  Java Result: " + result);
        System.out.println("  Go Expected: " + expectedOutputs);
        
        if (result != null && result.equals(expectedOutputs)) {
            System.out.println("\n  ✅✅✅ MATCH!");
        } else {
            System.out.println("\n  ❌ MISMATCH");
            if (result != null && expectedOutputs != null) {
                System.out.println("  Java length: " + result.length());
                System.out.println("  Go length: " + expectedOutputs.length());
            }
        }
        
        // 测试 InnerHash
        System.out.println("\n=== InnerHash 测试 ===");
        String inputs = "01000000b40a294ddf8c783b756ac2b75e79116b566854e9928383fed29d02e628956ca3";
        String expectedInnerHash = "92ae58fa82ce33cb9e68f7449363a2f0c5686f473942f7ce115aba4f095d0c31";
        
        String innerHash = CSkycoinSerializer.hashInner(inputs, expectedOutputs);
        System.out.println("  Java: " + innerHash);
        System.out.println("  Go:   " + expectedInnerHash);
        System.out.println("  Match: " + (innerHash.equals(expectedInnerHash) ? "✅" : "❌"));
    }
}
