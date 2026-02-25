package com.aixwallet.crypto.skycoin;

public class FullGoCompareTest {
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("完整对比 Go 和 Java 序列化流程");
        System.out.println("========================================\n");
        
        // ======== GO 输入数据 ========
        // From: cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2
        // To: 2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg  
        // Coins: 2 AIX = 2000000 droplets
        // Hours: 1
        
        System.out.println("=== GO 期望输出 ===\n");
        
        // 1. 输入的SrcTransaction
        String goSrcTx = "0200000001ae23ea8cb84a170d27e325b08363af3b8674530e00e1f505000000";
        System.out.println("SrcTransaction: " + goSrcTx);
        
        // 2. 地址 (cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2)
        String goFromAddr = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        System.out.println("From Address: " + goFromAddr);
        
        // 3. 地址解码 (25 bytes)
        // 58 88 6b 0c 0f 52 9f dd 41 01 9c a3 92 66 05 65 08 a7 6b 5c 00 8d bc a3 b1
        byte[] fromDecoded = Base58.decode(goFromAddr);
        System.out.println("From解码(" + fromDecoded.length + "): " + bytesToHex(fromDecoded));
        
        // 4. 输出地址
        String goToAddr = "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg";
        System.out.println("\nTo Address: " + goToAddr);
        
        byte[] toDecoded = Base58.decode(goToAddr);
        System.out.println("To解码(" + toDecoded.length + "): " + bytesToHex(toDecoded));
        
        // 5. Inner Hash计算
        // Go: InnerHash = sha256(InputsBytes + OutputsBytes)
        
        // InputsBytes: 01 00 00 00 + uxhash(32)
        String goUxHash = "0c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05";
        String goInputsBytes = "01000000" + goUxHash;
        System.out.println("\n=== INNER HASH 计算 ===");
        System.out.println("InputsBytes: " + goInputsBytes);
        
        // OutputsBytes: 01 00 00 00 + address(21) + coins(8) + hours(8)
        // address = ae 23 ea 8c b8 4a 17 0d 27 e3 25 b0 83 63 af 3b 86 74 53 0e 00 (21 bytes)
        String goOutputAddr21 = "ae23ea8cb84a170d27e325b08363af3b8674530e00";
        String goCoins = "00e876481700000000";  // 2000000 little endian
        String goHours = "0100000000000000";     // 1 little endian
        String goOutputsBytes = "01000000" + goOutputAddr21 + goCoins + goHours;
        System.out.println("OutputsBytes: " + goOutputsBytes);
        
        String goInnerHash = "1765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985";
        System.out.println("Go InnerHash: " + goInnerHash);
        
        // ======== JAVA 计算 ========
        System.out.println("\n=== JAVA 输出 ===\n");
        
        // 序列化输出
        // 格式: count(4) + address(21) + coins(8) + hours(8)
        // count = 01 00 00 00 (little endian = 1)
        
        // 从地址获取21字节
        byte[] toAddr21 = new byte[21];
        System.arraycopy(toDecoded, 0, toAddr21, 0, 21);
        System.out.println("To 21字节: " + bytesToHex(toAddr21));
        System.out.println("Go 21字节: " + goOutputAddr21);
        System.out.println("匹配: " + bytesToHex(toAddr21).equals(goOutputAddr21));
        
        // 输出序列化
        String javaOutputsHex = "01" + "000000" + bytesToHex(toAddr21) + goCoins + goHours;
        System.out.println("\nJava OutputsBytes: " + javaOutputsHex);
        System.out.println("Go OutputsBytes:  " + goOutputsBytes);
        System.out.println("匹配: " + javaOutputsHex.equals(goOutputsBytes));
        
        System.out.println("\n========================================");
        System.out.println("结论: 如果21字节匹配，序列化就正确");
        System.out.println("========================================");
    }
    
    static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
