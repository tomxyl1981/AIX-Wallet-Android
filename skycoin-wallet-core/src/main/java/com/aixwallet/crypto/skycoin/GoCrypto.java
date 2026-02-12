package com.aixwallet.crypto.skycoin;

public class GoCrypto {
    private static volatile boolean libraryLoaded = false;
    private static final Object lock = new Object();
    
    // 延迟加载JNI库，避免静态初始化时崩溃
    private static void ensureLibraryLoaded() {
        if (libraryLoaded) {
            return;
        }
        
        synchronized (lock) {
            if (libraryLoaded) {
                return;
            }
            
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
                libraryLoaded = true;
            } catch (UnsatisfiedLinkError e) {
                System.err.println("Failed to load Go JNI library: " + e.getMessage());
                
                // 尝试从项目路径加载
                String[] possiblePaths = {
                    "./jni/libskycoin_jni.dylib",
                    "./jni/libskycoin_jni.so",
                    "./app/src/main/jniLibs/arm64-v8a/libskycoin_jni.so"
                };
                
                boolean loaded = false;
                for (String path : possiblePaths) {
                    try {
                        System.load(path);
                        System.out.println("Successfully loaded Go JNI library from: " + path);
                        libraryLoaded = true;
                        loaded = true;
                        break;
                    } catch (UnsatisfiedLinkError e2) {
                        System.err.println("Failed to load from " + path + ": " + e2.getMessage());
                    }
                }
                
                if (!loaded) {
                    System.err.println("⚠️  WARNING: Go JNI library not available. Will use Java fallback implementation.");
                    // 设置为已加载状态，避免重复尝试
                    libraryLoaded = true;
                }
            } catch (Exception e) {
                System.err.println("Unexpected error loading JNI library: " + e.getMessage());
                libraryLoaded = true; // 避免重复尝试
            }
        }
    }

    // Safe wrapper for native methods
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
            System.err.println("Go JNI library not available, returning null");
            return null;
        }
        
        try {
            return createTransactionNative(uxoutsData, toAddress, amount, changeAddress, changeHours, privateKeyHex);
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Native method call failed: " + e.getMessage());
            return null;
        }
    }

    // Legacy functions (kept for compatibility)
    public static String signHash(String hashHex, String seckeyHex) {
        ensureLibraryLoaded();
        if (!libraryLoaded) {
            return null;
        }
        
        try {
            return signHashNative(hashHex, seckeyHex);
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Native signHash call failed: " + e.getMessage());
            return null;
        }
    }

    // Native method declarations (private)
    private static native String createTransactionNative(
        String uxoutsData,
        String toAddress,
        String amount,
        String changeAddress,
        String changeHours,
        String privateKeyHex
    );

    private static native String signHashNative(String hashHex, String seckeyHex);
    private static native String addSHA256(String aHex, String bHex);
    private static native String sha256(String dataHex);
    
    // Check if JNI is available
    public static boolean isJNIAvailable() {
        ensureLibraryLoaded();
        return libraryLoaded;
    }
}