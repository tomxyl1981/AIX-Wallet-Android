package com.aixwallet.crypto.skycoin;

public class GoCrypto {
    private static volatile boolean libraryLoaded = false;
    private static final Object lock = new Object();
    
    private static void ensureLibraryLoaded() {
        if (libraryLoaded) {
            return;
        }
        
        synchronized (lock) {
            if (libraryLoaded) {
                return;
            }
            
            System.out.println("=== Loading Go JNI Library ===");
            
            try {
                String customPath = System.getProperty("skycoin.jni.path");
                if (customPath != null && !customPath.isEmpty()) {
                    System.load(customPath);
                    System.out.println("✅ Loaded Go JNI library from custom path: " + customPath);
                } else {
                    System.loadLibrary("skycoin_jni");
                    System.out.println("✅ Loaded Go JNI library from default path");
                }
                libraryLoaded = true;
                System.out.println("=== Go JNI Library Loaded Successfully ===");
            } catch (UnsatisfiedLinkError e) {
                System.err.println("❌ Failed to load Go JNI library: " + e.getMessage());
                e.printStackTrace();
                
                // List all possible library locations
                String[] possiblePaths = {
                    "libskycoin_jni",
                    "/data/app-lib/com.aixwallet/libskycoin_jni",
                    "/data/data/com.aixwallet/lib/libskycoin_jni.so",
                };
                
                // Get library path from system
                String libPath = System.getProperty("java.library.path");
                System.out.println("Java library path: " + libPath);
                
                boolean loaded = false;
                for (String path : possiblePaths) {
                    try {
                        System.load(path);
                        System.out.println("✅ Successfully loaded: " + path);
                        libraryLoaded = true;
                        loaded = true;
                        break;
                    } catch (Exception e2) {
                        System.err.println("❌ Failed to load " + path + ": " + e2.getMessage());
                    }
                }
                
                if (!loaded) {
                    System.err.println("⚠️  WARNING: Go JNI library not available. Signatures will use Java implementation.");
                    libraryLoaded = true; // Mark as done to avoid retrying
                }
            } catch (Exception e) {
                System.err.println("❌ Unexpected error loading JNI library: " + e.getMessage());
                e.printStackTrace();
                libraryLoaded = true;
            }
        }
    }

    // Public API - JNI 创建交易
    // 对应 JNI 函数: Java_com_aixwallet_crypto_skycoin_GoCrypto_createTransaction
    public static String createTransaction(
        String uxoutsData,
        String toAddress,
        String amount,
        String changeAddress,
        String changeHours,
        String privateKeyHex
    ) {
        ensureLibraryLoaded();
        if (!libraryLoaded) {
            return null;
        }
        
        try {
            return createTransactionNative(uxoutsData, toAddress, amount, changeAddress, changeHours, privateKeyHex);
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Native method call failed: " + e.getMessage());
            return null;
        }
    }

    public static String signHash(String hashHex, String seckeyHex) {
        System.out.println("=== GoCrypto.signHash called ===");
        System.out.println("hashHex: " + (hashHex != null ? hashHex.substring(0, 16) + "..." : "null"));
        System.out.println("seckeyHex: " + (seckeyHex != null ? seckeyHex.substring(0, 16) + "..." : "null"));
        
        ensureLibraryLoaded();
        if (!libraryLoaded) {
            System.err.println("❌ libraryLoaded is false, returning null");
            return null;
        }
        
        try {
            String result = signHashNative(hashHex, seckeyHex);
            System.out.println("signHashNative returned: " + (result != null ? result.substring(0, 16) + "..." : "null"));
            return result;
        } catch (UnsatisfiedLinkError e) {
            System.err.println("❌ Native signHash call failed (UnsatisfiedLinkError): " + e.getMessage());
            e.printStackTrace();
            return null;
        } catch (Exception e) {
            System.err.println("❌ Native signHash call failed: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    // Native method declarations
    // 注意：方法名 createTransaction 会映射到 JNI 函数 Java_com_aixwallet_crypto_skycoin_GoCrypto_createTransaction
    // 使用 createTransactionNative 会被映射到 Java_com_aixwallet_crypto_skycoin_GoCrypto_createTransactionNative
    private static native String createTransactionNative(
        String uxoutsData,
        String toAddress,
        String amount,
        String changeAddress,
        String changeHours,
        String privateKeyHex
    );

    private static native String signHashNative(String hashHex, String seckeyHex);
    
    public static boolean isJNIAvailable() {
        ensureLibraryLoaded();
        return libraryLoaded;
    }
}
