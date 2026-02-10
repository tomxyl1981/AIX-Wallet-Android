package com.aixwallet.crypto.skycoin;

public class RipeMD160 {

    // RIPEMD-160 constants
    private static final int[] K = {
        0x00000000, 0x5a827999, 0x6ed9eba1, 0x8f1bbcdc, 0xa953fd4e
    };

    private static final int[] KK = {
        0x50a28be6, 0x5c4dd124, 0x6d703ef3, 0x7a6d76e9, 0x00000000
    };

    // Left lane rotation amounts
    private static final int[] s = {
        11, 14, 15, 12, 5, 8, 7, 9, 11, 13, 14, 15, 6, 7, 9, 8,
        11, 13, 6, 7, 14, 9, 13, 15, 14, 8, 13, 6, 5, 12, 7, 5,
        11, 12, 14, 15, 14, 15, 9, 8, 9, 14, 5, 6, 8, 6, 5, 12,
        9, 15, 5, 11, 6, 8, 13, 12, 5, 12, 13, 14, 11, 8, 5, 6,
        8, 6, 4, 13, 1, 11, 7, 7, 12, 7, 6, 8, 13, 7, 9, 5
    };

    // Right lane rotation amounts
    private static final int[] ss = {
        8, 9, 9, 11, 13, 15, 15, 5, 7, 7, 8, 11, 14, 14, 12, 6,
        9, 7, 15, 11, 8, 6, 6, 14, 12, 13, 5, 14, 13, 13, 7, 5,
        9, 7, 15, 11, 8, 6, 6, 14, 12, 13, 5, 14, 13, 13, 7, 5,
        15, 5, 3, 7, 14, 6, 9, 8, 7, 4, 12, 2, 7, 5, 10, 7,
        11, 13, 6, 7, 14, 8, 13, 6, 5, 12, 7, 5, 11, 12, 14, 15
    };

    // Left lane index permutations
    private static final int[] r = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15,
        7, 4, 13, 1, 10, 6, 15, 3, 12, 0, 9, 5, 2, 14, 11, 8,
        3, 10, 14, 4, 9, 15, 2, 8, 13, 7, 12, 6, 1, 5, 11, 0,
        1, 9, 11, 10, 0, 8, 12, 4, 13, 3, 7, 15, 14, 5, 6, 2,
        4, 0, 5, 9, 7, 2, 10, 14, 1, 3, 8, 11, 6, 15, 13, 12
    };

    // Right lane index permutations
    private static final int[] rr = {
        5, 14, 7, 0, 9, 2, 11, 4, 13, 6, 15, 8, 1, 10, 3, 12,
        6, 11, 3, 7, 0, 13, 5, 10, 14, 15, 8, 12, 4, 9, 1, 2,
        15, 5, 1, 3, 7, 14, 6, 9, 11, 8, 12, 2, 10, 0, 4, 13,
        8, 6, 4, 1, 3, 11, 15, 0, 5, 12, 2, 13, 9, 7, 10, 14,
        12, 15, 10, 4, 1, 5, 8, 7, 6, 2, 13, 14, 0, 3, 9, 11
    };

    // F-function definitions
    private static int f(int x, int y, int z, int round) {
        if (round < 16) return (x & y) | (~x & z);
        if (round < 32) return (x & y) | (x & z) | (y & z);
        if (round < 48) return x ^ y ^ z;
        if (round < 64) return (y ^ (x | (~z)));
        return x ^ (y | (~z));
    }

    private static int fP(int x, int y, int z, int round) {
        if (round < 16) return x ^ y ^ z;
        if (round < 32) return (x & y) | (~x & z);
        if (round < 48) return (x | (~y)) ^ z;
        if (round < 64) return (y ^ (x | (~z)));
        return (x & z) | (y & (~z));
    }

    public static byte[] hash(byte[] input) {
        // Initialize variables
        int h0 = 0x67452301;
        int h1 = 0xefcdab89;
        int h2 = 0x98badcfe;
        int h3 = 0x10325476;
        int h4 = 0xc3d2e1f0;

        int h0p = 0x67452301;
        int h1p = 0xefcdab89;
        int h2p = 0x98badcfe;
        int h3p = 0x10325476;
        int h4p = 0xc3d2e1f0;

        // Pre-processing: append padding bits
        int bitLength = input.length * 8;
        int paddedLength = ((input.length + 9 + 63) / 64) * 64;
        byte[] padded = new byte[paddedLength];
        System.arraycopy(input, 0, padded, 0, input.length);
        padded[input.length] = (byte) 0x80;

        // Append length in bits
        padded[paddedLength - 8] = (byte) ((bitLength >>> 56) & 0xff);
        padded[paddedLength - 7] = (byte) ((bitLength >>> 48) & 0xff);
        padded[paddedLength - 6] = (byte) ((bitLength >>> 40) & 0xff);
        padded[paddedLength - 5] = (byte) ((bitLength >>> 32) & 0xff);
        padded[paddedLength - 4] = (byte) ((bitLength >>> 24) & 0xff);
        padded[paddedLength - 3] = (byte) ((bitLength >>> 16) & 0xff);
        padded[paddedLength - 2] = (byte) ((bitLength >>> 8) & 0xff);
        padded[paddedLength - 1] = (byte) (bitLength & 0xff);

        // Process each 512-bit block
        for (int i = 0; i < paddedLength; i += 64) {
            int[] X = new int[16];

            // Create 32-bit words from the input block (big-endian)
            for (int j = 0; j < 16; j++) {
                X[j] = ((padded[i + j * 4] & 0xff) << 24) |
                       ((padded[i + j * 4 + 1] & 0xff) << 16) |
                       ((padded[i + j * 4 + 2] & 0xff) << 8) |
                       (padded[i + j * 4 + 3] & 0xff);
            }

            // Initialize working variables
            int A = h0, B = h1, C = h2, D = h3, E = h4;
            int Ap = h0p, Bp = h1p, Cp = h2p, Dp = h3p, Ep = h4p;

            // Main compression function - Left and right lanes in parallel
            for (int j = 0; j < 80; j++) {
                int temp, temp2;
                int round = j;

                // Left lane
                temp = Integer.rotateLeft(A + f(B, C, D, round) + X[r[j]] + K[round / 16], s[j]) + E;
                A = E;
                E = D;
                D = Integer.rotateLeft(C, 10);
                C = B;
                B = temp;

                // Right lane
                temp2 = Integer.rotateLeft(Ap + fP(Bp, Cp, Dp, round) + X[rr[j]] + KK[round / 16], ss[j]) + Ep;
                Ap = Ep;
                Ep = Dp;
                Dp = Integer.rotateLeft(Cp, 10);
                Cp = Bp;
                Bp = temp2;
            }

            // Combine results
            int T = h1 + C + Ep;
            h1 = h2 + D + Bp;
            h2 = h3 + E + Ap;
            h3 = h4 + A + Bp;
            h4 = h0 + A + B;
            h0 = T;

            T = h1p + Cp + D;
            h1p = h2p + Dp + E;
            h2p = h3p + Ep + A;
            h3p = h4p + Ap + B;
            h4p = h0p + Ap + Bp;
            h0p = T;
        }

        // Produce the final hash value (big-endian)
        byte[] result = new byte[20];
        result[0] = (byte) (h0 >>> 24);
        result[1] = (byte) (h0 >>> 16);
        result[2] = (byte) (h0 >>> 8);
        result[3] = (byte) (h0);
        result[4] = (byte) (h1 >>> 24);
        result[5] = (byte) (h1 >>> 16);
        result[6] = (byte) (h1 >>> 8);
        result[7] = (byte) (h1);
        result[8] = (byte) (h2 >>> 24);
        result[9] = (byte) (h2 >>> 16);
        result[10] = (byte) (h2 >>> 8);
        result[11] = (byte) (h2);
        result[12] = (byte) (h3 >>> 24);
        result[13] = (byte) (h3 >>> 16);
        result[14] = (byte) (h3 >>> 8);
        result[15] = (byte) (h3);
        result[16] = (byte) (h4 >>> 24);
        result[17] = (byte) (h4 >>> 16);
        result[18] = (byte) (h4 >>> 8);
        result[19] = (byte) (h4);

        return result;
    }
}