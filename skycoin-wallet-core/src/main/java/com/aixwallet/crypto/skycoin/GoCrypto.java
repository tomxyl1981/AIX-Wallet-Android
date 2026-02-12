package com.aixwallet.crypto.skycoin;

public class GoCrypto {
    static {
        try {
            // 首先尝试从系统属性获取库路径
            String customPath = System.getProperty("skycoin.jni.path");
            if (customPath != null && !customPath.isEmpty()) {
                System.load(customPath);
                System.out.println("Loaded Go JNI library from custom path: " + customPath);
            } else {
                // 尝试默认加载
                System.loadLibrary("skycoin_jni");
                System.out.println("Loaded Go JNI library from default path");
            }
        } catch (UnsatisfiedLinkError e) {
            System.out.println("Failed to load Go JNI library from default path: " + e.getMessage());
            
            // 尝试从项目路径加载
            String[] possiblePaths = {
                "/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/jni/libskycoin_jni.dylib",
                "/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/jni/libskycoin_jni.so",
                "/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/app/src/main/jniLibs/arm64-v8a/libskycoin_jni.so"
            };
            
            boolean loaded = false;
            for (String path : possiblePaths) {
                try {
                    System.load(path);
                    System.out.println("Successfully loaded Go JNI library from: " + path);
                    loaded = true;
                    break;
                } catch (UnsatisfiedLinkError e2) {
                    System.out.println("Failed to load from " + path + ": " + e2.getMessage());
                }
            }
            
            if (!loaded) {
                System.out.println("⚠️  WARNING: Go JNI library not available. Falling back to Java implementation.");
                // 不抛出异常，允许程序继续运行使用Java实现
            }
        }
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
    
    // Helper method to set custom library path for testing
    public static void setLibraryPath(String path) {
        System.setProperty("skycoin.jni.path", path);
    }
}