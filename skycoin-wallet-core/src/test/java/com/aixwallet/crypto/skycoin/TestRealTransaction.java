package com.aixwallet.crypto.skycoin;

import java.util.*;

public class TestRealTransaction {
    public static void main(String[] args) {
        System.out.println("=== 测试真实交易场景 (SkycoinEncoder) ===\n");

        // 数据来自日志
        String fromAddr = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        String toAddr = "2MQNrb4U77GC11minBShAi1oC38WxLNL3rw";
        String uxid = "dceb6e7d24da37ea20b9133a37ce3c904ddcdd17744059159c2ca87ed088cc97";
        long toCoins = 9000000;
        long changeCoins = 1000000;
        long toHours = 1;
        long changeHours = 0;

        System.out.println("From: " + fromAddr);
        System.out.println("To: " + toAddr);
        System.out.println("To Coins: " + toCoins);
        System.out.println("Change Coins: " + changeCoins);

        // 测试 SkycoinEncoder.serializeOutputs
        List<SkycoinTransaction.TransactionOutput> outputs = new ArrayList<>();
        outputs.add(new SkycoinTransaction.TransactionOutput(toAddr, toCoins, toHours));
        outputs.add(new SkycoinTransaction.TransactionOutput(fromAddr, changeCoins, changeHours));

        byte[] outputsBytes = SkycoinEncoder.serializeOutputs(outputs);
        String outputsHex = bytesToHex(outputsBytes);
        System.out.println("\nJava Outputs hex: " + outputsHex);
        System.out.println("Java Outputs len: " + outputsBytes.length + " bytes");

        // 用 C 序列化器对比
        System.load("/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/jni/libskycoin_serializer.dylib");

        String addresses = toAddr + "," + fromAddr;
        String coinsArr = toCoins + "," + changeCoins;
        String hoursArr = toHours + "," + changeHours;

        String cOutputs = CSkycoinSerializer.serializeMultipleOutputs(addresses, coinsArr, hoursArr);
        System.out.println("C Outputs hex:    " + cOutputs);

        boolean outputsMatch = outputsHex.equals(cOutputs);
        System.out.println("\nOutputs match: " + (outputsMatch ? "✅" : "❌"));

        if (!outputsMatch) {
            // 找第一个不同的位置
            int minLen = Math.min(outputsHex.length(), cOutputs.length());
            for (int i = 0; i < minLen; i++) {
                if (outputsHex.charAt(i) != cOutputs.charAt(i)) {
                    System.out.println("First diff at position " + i);
                    System.out.println("Java: ..." + outputsHex.substring(Math.max(0, i - 20), Math.min(outputsHex.length(), i + 20)) + "...");
                    System.out.println("C:    ..." + cOutputs.substring(Math.max(0, i - 20), Math.min(cOutputs.length(), i + 20)) + "...");
                    break;
                }
            }
        }

        // 测试 inputs
        byte[] inputsBytes = SkycoinEncoder.serializeSliceOfSHA256(Arrays.asList(uxid));
        String inputsHex = bytesToHex(inputsBytes);
        System.out.println("\nJava Inputs hex: " + inputsHex);

        String cInputs = CSkycoinSerializer.serializeInputs(uxid);
        System.out.println("C Inputs hex:    " + cInputs);
        System.out.println("Inputs match: " + (inputsHex.equals(cInputs) ? "✅" : "❌"));

        // 测试 InnerHash
        String cInnerHash = CSkycoinSerializer.hashInner(inputsHex, cOutputs);
        System.out.println("\nC InnerHash: " + cInnerHash);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
