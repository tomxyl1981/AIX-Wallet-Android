package com.aixwallet.crypto.skycoin;

import org.bouncycastle.crypto.digests.RIPEMD160Digest;
import java.security.MessageDigest;

public class TestAddress {
    public static void main(String[] args) {
        // 您的公钥
        String pubKeyHex = "032bfe691b0446f2a6fbd3f931930e11a194f1d8a999ee7bb8c6ade74f459b05d0";
        byte[] pubKeyBytes = hexToBytes(pubKeyHex);
        
        String address = generateAddress(pubKeyBytes);
        System.out.println("Public Key: " + pubKeyHex);
        System.out.println("Generated Address: " + address);
        System.out.println("Expected Address: cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2");
        System.out.println("Match: " + address.equals("cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2"));
    }
    
    public static String generateAddress(byte[] publicKeyBytes) {
        // RIPEMD160(pubkey) - 正确做法
        RIPEMD160Digest ripeMd160 = new RIPEMD160Digest();
        ripeMd160.update(publicKeyBytes, 0, publicKeyBytes.length);
        byte[] ripeMd160Hash = new byte[20];
        ripeMd160.doFinal(ripeMd160Hash, 0);
        
        // Version(0x00) + Key(20) + SHA256(Version || Key)[:4]
        byte version = 0x00;
        byte[] versionAndKey = new byte[21];
        versionAndKey[0] = version;
        System.arraycopy(ripeMd160Hash, 0, versionAndKey, 1, 20);
        
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] checksum = digest.digest(versionAndKey);
            byte[] checksum2 = digest.digest(checksum);
            
            byte[] addressBytes = new byte[25];
            System.arraycopy(versionAndKey, 0, addressBytes, 0, 21);
            System.arraycopy(checksum2, 0, addressBytes, 21, 4);
            
            return Base58.encode(addressBytes);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 failed", e);
        }
    }
    
    private static byte[] hexToBytes(String hex) {
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }
}
