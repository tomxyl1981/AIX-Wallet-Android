package com.aixwallet.crypto.skycoin;

public class CSerializerTest {
    static {
        System.load("/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/jni/libskycoin_serializer.dylib");
    }

    public static void main(String[] args) {
        System.out.println("=== C Serializer Test (go_step5.txt) ===\n");

        // 正确的测试数据 (来自 go_step5.txt)
        // 发送方: cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2
        // 接收方: 2D55rxQZa9H1s8BH7SFceti73gQqG4Hoxdo (不是 1Gsmbt...)
        
        String toAddress = "2D55rxQZa9H1s8BH7SFceti73gQqG4Hoxdo";  // 正确的接收方!
        String inputHash = "0c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05";
        long coins = 100000000000L;
        long hours = 0L;
        String expectedInnerHash = "1765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985";
        String expectedInputsBytes = "010000000c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05";
        String expectedOutputsBytes = "0100000000ae23ea8cb84a170d27e325b08363af3b8674530e00e87648170000000000000000000000";
        String signature = "6d239684df684cb1295da21f2bbb536c47eaae018b58ad2d99abcff5e6d322f11a5c2e905e9675f3dc5ecb018fc59730bfe7e4d543e3fc812cc8579574f0f62601";
        String expectedTx = "b7000000001765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985010000006d239684df684cb1295da21f2bbb536c47eaae018b58ad2d99abcff5e6d322f11a5c2e905e9675f3dc5ecb018fc59730bfe7e4d543e3fc812cc8579574f0f62601010000000c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e050100000000ae23ea8cb84a170d27e325b08363af3b8674530e00e87648170000000000000000000000";

        // Test 1: 地址解码
        System.out.println("Test 1: 地址解码");
        byte[] addrBytes = Base58.decode(toAddress);
        StringBuilder addrHex = new StringBuilder();
        for (byte b : addrBytes) {
            addrHex.append(String.format("%02x", b & 0xff));
        }
        System.out.println("  To Address: " + toAddress);
        System.out.println("  Decoded (25): " + addrHex.toString());
        System.out.println("  [0:20] Key:   " + addrHex.toString().substring(0, 40));
        System.out.println("  [20] Version: " + addrHex.toString().substring(40, 42));
        System.out.println("  [21:25] CS:   " + addrHex.toString().substring(42, 50));
        System.out.println();

        // Test 2: Inputs
        System.out.println("Test 2: Serialize Inputs");
        String cInputs = CSkycoinSerializer.serializeInputs(inputHash);
        System.out.println("  Java: " + cInputs);
        System.out.println("  Go:   " + expectedInputsBytes);
        System.out.println("  匹配: " + (cInputs.equals(expectedInputsBytes) ? "✅" : "❌"));
        System.out.println();

        // Test 3: Outputs
        System.out.println("Test 3: Serialize Outputs");
        String cOutputs = CSkycoinSerializer.serializeOutputs(toAddress, coins, hours);
        System.out.println("  Java: " + cOutputs);
        System.out.println("  Go:   " + expectedOutputsBytes);
        System.out.println("  匹配: " + (cOutputs.equals(expectedOutputsBytes) ? "✅" : "❌"));
        System.out.println();

        // Test 4: InnerHash
        System.out.println("Test 4: Hash Inner");
        String cInnerHash = CSkycoinSerializer.hashInner(expectedInputsBytes, expectedOutputsBytes);
        System.out.println("  Java: " + cInnerHash);
        System.out.println("  Go:   " + expectedInnerHash);
        System.out.println("  匹配: " + (cInnerHash.equals(expectedInnerHash) ? "✅" : "❌"));
        System.out.println();

        // Test 5: Full Transaction
        System.out.println("Test 5: Full Transaction");
        String fullTx = CSkycoinSerializer.serializeTransaction(
            expectedInnerHash, signature, inputHash, toAddress, coins, hours);
        System.out.println("  Java: " + fullTx);
        System.out.println("  Go:   " + expectedTx);
        
        if (fullTx != null && fullTx.equals(expectedTx)) {
            System.out.println("  匹配: ✅✅✅ PERFECT MATCH!");
        } else {
            System.out.println("  匹配: ❌");
        }
    }
}
