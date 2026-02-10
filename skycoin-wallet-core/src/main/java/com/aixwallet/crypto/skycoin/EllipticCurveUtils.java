package com.aixwallet.crypto.skycoin;

import java.math.BigInteger;

/**
 * SECP256k1 Elliptic Curve Utility
 *
 * Implementation of elliptic curve cryptography for Skycoin
 * Uses SECP256k1 curve parameters
 */
public class EllipticCurveUtils {

    // SECP256k1 curve parameters
    private static final BigInteger P = new BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F", 16);
    private static final BigInteger A = BigInteger.ZERO;
    private static final BigInteger B = BigInteger.valueOf(7);
    private static final BigInteger N = new BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141", 16);
    private static final BigInteger Gx = new BigInteger("79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798", 16);
    private static final BigInteger Gy = new BigInteger("483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8", 16);
    private static final BigInteger G = new BigInteger(Gx.toString() + Gy.toString(), 16);

    /**
     * Normalizes private key to 32 bytes
     */
    public static byte[] normalizePrivateKey(byte[] privateKey) {
        if (privateKey.length == 32) return privateKey;
        byte[] normalized = new byte[32];
        if (privateKey.length > 32) {
            System.arraycopy(privateKey, 0, normalized, 0, 32);
        } else {
            System.arraycopy(privateKey, 0, normalized, 32 - privateKey.length, privateKey.length);
        }
        return normalized;
    }

    /**
     * Derives public key from private key using SECP256k1
     */
    public static byte[] derivePublicKeyFromPrivateKey(byte[] privateKeyBytes) {
        if (privateKeyBytes.length != 32) {
            throw new IllegalArgumentException("Private key must be 32 bytes");
        }

        BigInteger privateKey = new BigInteger(1, privateKeyBytes);

        // Check if private key is within valid range
        if (privateKey.compareTo(BigInteger.ZERO) <= 0 || privateKey.compareTo(N) >= 0) {
            throw new IllegalArgumentException("Invalid private key");
        }

        // Perform point multiplication: public_key = private_key * G
        BigInteger publicKey = pointMultiply(privateKey, G);

        return publicKey.toByteArray();
    }

    /**
     * Montgomery ladder point multiplication for better security
     */
    private static BigInteger pointMultiply(BigInteger privateKey, BigInteger point) {
        BigInteger[] result = {BigInteger.ZERO, BigInteger.ONE};
        BigInteger[] current = {BigInteger.ZERO, point};

        for (int i = privateKey.bitLength() - 1; i >= 0; i--) {
            if (privateKey.testBit(i)) {
                result = addPoints(result, current);
                current = doublePoint(current);
            } else {
                current = addPoints(result, current);
                result = doublePoint(result);
            }
        }

        return result[1];
    }

    /**
     * Point addition on elliptic curve
     */
    private static BigInteger[] addPoints(BigInteger[] p1, BigInteger[] p2) {
        BigInteger x1 = p1[0];
        BigInteger y1 = p1[1];
        BigInteger x2 = p2[0];
        BigInteger y2 = p2[1];

        if (x1.equals(BigInteger.ZERO)) {
            return p2;
        }
        if (x2.equals(BigInteger.ZERO)) {
            return p1;
        }

        if (x1.equals(x2)) {
            if (y1.equals(y2)) {
                return doublePoint(p1);
            } else {
                return new BigInteger[]{BigInteger.ZERO, BigInteger.ZERO};
            }
        }

        // Calculate lambda
        BigInteger lambda = y2.subtract(y1).multiply(x2.subtract(x1).modInverse(P)).mod(P);

        // Calculate x3 = lambda^2 - x1 - x2 mod P
        BigInteger x3 = lambda.multiply(lambda).subtract(x1).subtract(x2).mod(P);

        // Calculate y3 = lambda(x1 - x3) - y1 mod P
        BigInteger y3 = lambda.multiply(x1.subtract(x3)).subtract(y1).mod(P);

        return new BigInteger[]{x3, y3};
    }

    /**
     * Point doubling on elliptic curve
     */
    private static BigInteger[] doublePoint(BigInteger[] p) {
        BigInteger x = p[0];
        BigInteger y = p[1];

        if (y.equals(BigInteger.ZERO)) {
            return new BigInteger[]{BigInteger.ZERO, BigInteger.ZERO};
        }

        // Calculate lambda = (3*x^2 + a) / (2*y) mod P
        BigInteger lambda = x.pow(2).multiply(BigInteger.valueOf(3)).multiply(y.multiply(BigInteger.valueOf(2)).modInverse(P)).mod(P);

        // Calculate x3 = lambda^2 - 2*x mod P
        BigInteger x3 = lambda.multiply(lambda).subtract(x.multiply(BigInteger.valueOf(2))).mod(P);

        // Calculate y3 = lambda(x - x3) - y mod P
        BigInteger y3 = lambda.multiply(x.subtract(x3)).subtract(y).mod(P);

        return new BigInteger[]{x3, y3};
    }
}