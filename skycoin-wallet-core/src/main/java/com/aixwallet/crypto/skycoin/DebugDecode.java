package com.aixwallet.crypto.skycoin;

public class DebugDecode {
    public static void main(String[] args) {
        String addr = "2MQNrb4U77GC11minBShAi1oC38WxLNL3rw";
        byte[] decoded = Base58.decode(addr);
        
        System.out.println("完整25字节: " + bytesToHex(decoded));
        System.out.println("长度: " + decoded.length);
        
        for (int i = 0; i < decoded.length; i++) {
            System.out.println("字节[" + i + "]: " + String.format("%02x", decoded[i]));
        }
    }
    
    static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
