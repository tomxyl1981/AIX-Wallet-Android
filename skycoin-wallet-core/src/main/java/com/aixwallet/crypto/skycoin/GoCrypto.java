package com.aixwallet.crypto.skycoin;

public class GoCrypto {
    static {
        System.loadLibrary("skycoin_jni");
    }

    // Complete transaction creation in Go
    // uxoutsData format: srcTx1,addr1,coins1,hours1;srcTx2,addr2,coins2,hours2;...
    public static native String createTransaction(
        String uxoutsData,
        String toAddress,
        String amount,
        String changeAddress,
        String changeHours,
        String privateKeyHex
    );

    // Calculate UXOut hash (UxBody.Hash)
    public static native String hashUxOut(
        String srcTx,
        String address,
        String coins,
        String hours
    );

    // Legacy functions (kept for compatibility)
    public static native String signHash(String hashHex, String seckeyHex);
    public static native String addSHA256(String aHex, String bHex);
    public static native String sha256(String dataHex);
    public static native String serializeTransaction(
        String innerHashHex,
        String sigsJson,
        String inputsJson,
        String outputsJson
    );
    public static native String createAndSignTransaction(
        String inputsJson,
        String outputsJson,
        String privateKeyHex
    );
    public static native String hashInner(
        String inputsJson,
        String outputsJson
    );
}
