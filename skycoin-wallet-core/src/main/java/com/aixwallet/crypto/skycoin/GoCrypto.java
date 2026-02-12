package com.aixwallet.crypto.skycoin;

public class GoCrypto {
    static {
        System.loadLibrary("skycoin_jni");
    }

    public static native String signHash(String hashHex, String seckeyHex);

    public static native String addSHA256(String aHex, String bHex);

    public static native String sha256(String dataHex);

    public static native String serializeTransaction(
        String innerHashHex,
        String sigsJson,
        String inputsJson,
        String outputsJson
    );
}
