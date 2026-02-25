package com.aixwallet.crypto.skycoin;

public class JniVerificationTest {

    public static void main(String[] args) {
        System.out.println("=== JNI Verification Test ===\n");

        // 检查 JNI 是否可用
        boolean jniAvailable = GoCrypto.isJNIAvailable();
        System.out.println("JNI Available: " + jniAvailable);

        if (!jniAvailable) {
            System.out.println("ERROR: JNI not available!");
            return;
        }

        // 从 go_step5.txt 的测试数据
        String uxoutsData = "0c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05,cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2,100000000000,0,0200000001ae23ea8cb84a170d27e325b08363af3b8674530e00e1f505000000";

        String toAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        String amount = "100000000000";  // 1 coin in droplets
        String changeAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";  // Same as from address for test
        String changeHours = "0";
        String privateKey = "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229";

        System.out.println("Input data:");
        System.out.println("  uxoutsData: " + uxoutsData);
        System.out.println("  toAddress: " + toAddress);
        System.out.println("  amount: " + amount);
        System.out.println("  changeAddress: " + changeAddress);
        System.out.println("  changeHours: " + changeHours);
        System.out.println("  privateKey: " + privateKey);
        System.out.println();

        try {
            String result = GoCrypto.createTransaction(
                uxoutsData,
                toAddress,
                amount,
                changeAddress,
                changeHours,
                privateKey
            );

            System.out.println("=== JNI Result ===");
            System.out.println("Result: " + result);
            System.out.println("Length: " + (result != null ? result.length() : 0));

            if (result != null && result.length() > 0) {
                // Expected from go_step5.txt:
                // SerializedBytes: b7000000001765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985010000006d239684df684cb1295da21f2bbb536c47eaae018b58ad2d99abcff5e6d322f11a5c2e905e9675f3dc5ecb018fc59730bfe7e4d543e3fc812cc8579574f0f62601010000000c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e050100000000ae23ea8cb84a170d27e325b08363af3b8674530e00e87648170000000000000000000000
                String expected = "b7000000001765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985010000006d239684df684cb1295da21f2bbb536c47eaae018b58ad2d99abcff5e6d322f11a5c2e905e9675f3dc5ecb018fc59730bfe7e4d543e3fc812cc8579574f0f62601010000000c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e050100000000ae23ea8cb84a170d27e325b08363af3b8674530e00e87648170000000000000000000000";

                System.out.println("\n=== Comparison ===");
                System.out.println("Expected: " + expected);
                System.out.println("Expected length: " + expected.length());

                if (result.equals(expected)) {
                    System.out.println("\n✅ RESULT MATCHES! JNI produces correct output!");
                } else {
                    System.out.println("\n❌ MISMATCH!");
                    System.out.println("Result length: " + result.length());
                    System.out.println("Expected length: " + expected.length());
                    
                    // Find first difference
                    int minLen = Math.min(result.length(), expected.length());
                    for (int i = 0; i < minLen; i++) {
                        if (result.charAt(i) != expected.charAt(i)) {
                            System.out.println("First difference at position " + i);
                            System.out.println("Result: ... " + result.substring(Math.max(0, i-10), i+20) + " ...");
                            System.out.println("Expect: ... " + expected.substring(Math.max(0, i-10), i+20) + " ...");
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
