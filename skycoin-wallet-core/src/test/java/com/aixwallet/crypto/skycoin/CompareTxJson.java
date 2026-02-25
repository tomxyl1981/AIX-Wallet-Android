package com.aixwallet.crypto.skycoin;

import org.json.JSONObject;

public class CompareTxJson {
    public static void main(String[] args) {
        System.out.println("=== Java 交易结构 (序列化前) ===\n");
        
        // 数据来自 go_step5.txt
        String toAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        String inputUxid = "0c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05";
        long coins = 100000000000L;
        long hours = 0L;
        
        // 打印交易结构
        JSONObject tx = new JSONObject();
        tx.put("length", 183);
        tx.put("type", 0);
        tx.put("innerHash", "1765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985");
        
        // Sigs (来自 go_step5.txt)
        tx.put("sigs", new org.json.JSONArray()
            .put("6d239684df684cb1295da21f2bbb536c47eaae018b58ad2d99abcff5e6d322f11a5c2e905e9675f3dc5ecb018fc59730bfe7e4d543e3fc812cc8579574f0f62601"));
        
        // Inputs
        tx.put("inputs", new org.json.JSONArray()
            .put(inputUxid));
        
        // Outputs
        JSONObject output = new JSONObject();
        output.put("address", toAddress);
        output.put("coins", coins);
        output.put("hours", hours);
        
        // 地址解码
        byte[] addrBytes = Base58.decode(toAddress);
        StringBuilder addrHex = new StringBuilder();
        for (byte b : addrBytes) {
            addrHex.append(String.format("%02x", b & 0xff));
        }
        output.put("addressBytes", addrHex.toString());
        output.put("addressBytesLength", addrBytes.length);
        
        tx.put("outputs", new org.json.JSONArray().put(output));
        
        System.out.println(tx.toString(2));
        
        // Go 期望的数据
        System.out.println("\n=== Go 期望的交易结构 (来自 go_step5.txt) ===\n");
        JSONObject goTx = new JSONObject();
        goTx.put("length", 183);
        goTx.put("type", 0);
        goTx.put("innerHash", "1765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985");
        goTx.put("sigs", new org.json.JSONArray()
            .put("6d239684df684cb1295da21f2bbb536c47eaae018b58ad2d99abcff5e6d322f11a5c2e905e9675f3dc5ecb018fc59730bfe7e4d543e3fc812cc8579574f0f62601"));
        goTx.put("inputs", new org.json.JSONArray()
            .put(inputUxid));
        
        JSONObject goOutput = new JSONObject();
        goOutput.put("address", toAddress);
        goOutput.put("addressBytes", "00ae23ea8cb84a170d27e325b08363af3b8674530e");  // 来自 go_step5.txt
        goOutput.put("coins", coins);
        goOutput.put("hours", hours);
        goTx.put("outputs", new org.json.JSONArray().put(goOutput));
        
        System.out.println(goTx.toString(2));
        
        System.out.println("\n=== 对比 ===");
        System.out.println("Java addressBytes: " + addrHex.toString());
        System.out.println("Go addressBytes:   00ae23ea8cb84a170d27e325b08363af3b8674530e");
        System.out.println("Match: " + addrHex.toString().equals("00ae23ea8cb84a170d27e325b08363af3b8674530e"));
    }
}
