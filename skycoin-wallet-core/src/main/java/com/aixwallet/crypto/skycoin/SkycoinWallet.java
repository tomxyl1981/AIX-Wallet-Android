package com.aixwallet.crypto.skycoin;

import org.bouncycastle.crypto.digests.RIPEMD160Digest;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.encoders.Hex;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class SkycoinWallet {
    private String address;
    private String publicKey;
    private String privateKey;
    private String seed;

    private static final org.bouncycastle.asn1.x9.X9ECParameters PARAMS = 
        org.bouncycastle.asn1.sec.SECNamedCurves.getByName("secp256k1");
    private static final org.bouncycastle.math.ec.ECCurve CURVE = PARAMS.getCurve();
    private static final ECPoint G = PARAMS.getG();
    private static final BigInteger ORDER = PARAMS.getN();

    private static final int PBKDF2_ITERATIONS = 2048;
    private static final int SEED_LENGTH = 64;

    public static SkycoinWallet fromMnemonic(String mnemonic) {
        byte[] seedBytes = mnemonicToSeed(mnemonic, "");
        return new SkycoinWallet(seedBytes, mnemonic);
    }

    public static SkycoinWallet fromMnemonic(String mnemonic, String passphrase) {
        byte[] seedBytes = mnemonicToSeed(mnemonic, passphrase);
        return new SkycoinWallet(seedBytes, mnemonic);
    }

    private static byte[] mnemonicToSeed(String mnemonic, String passphrase) {
        try {
            String salt = "mnemonic" + passphrase;
            PBEKeySpec spec = new PBEKeySpec(
                mnemonic.toCharArray(),
                salt.getBytes(StandardCharsets.UTF_8),
                PBKDF2_ITERATIONS,
                SEED_LENGTH * 8
            );
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512");
            return factory.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new RuntimeException("Failed to derive seed from mnemonic", e);
        }
    }

    /**
     * Generates a random 12-word mnemonic phrase
     * @return A 12-word mnemonic phrase
     */
    public static String generateMnemonic() {
        return MnemonicUtils.generateMnemonic();
    }

    private SkycoinWallet(byte[] seedBytes, String mnemonic) {
        this.seed = mnemonic;
        
        byte[][] keys = generateDeterministicKeyPair(seedBytes);
        byte[] publicKeyBytes = keys[0];
        byte[] privateKeyBytes = keys[1];
        
        this.publicKey = Hex.toHexString(publicKeyBytes);
        this.privateKey = Hex.toHexString(privateKeyBytes);
        this.address = generateAddress(publicKeyBytes);
    }

    private static byte[][] generateDeterministicKeyPair(byte[] seedIn) {
        byte[] seed1 = secp256k1Hash(seedIn);
        byte[] seed2 = sha256(concat(seedIn, seed1));
        
        return generateKeyPair(seed2);
    }

    private static byte[] secp256k1Hash(byte[] hash) {
        byte[] hash1 = sha256(hash);
        
        byte[][] keys1 = generateKeyPair(hash1);
        byte[] seckey1 = keys1[1];
        
        byte[] hash2 = sha256(hash1);
        byte[][] keys2 = generateKeyPair(hash2);
        byte[] pubkey2 = keys2[0];
        
        byte[] ecdh = ecdh(pubkey2, seckey1);
        
        return sha256(concat(hash1, ecdh));
    }

    private static byte[] ecdh(byte[] pubkey, byte[] seckey) {
        ECPoint pub = CURVE.decodePoint(pubkey).normalize();
        BigInteger d = new BigInteger(1, seckey);
        ECPoint result = pub.multiply(d).normalize();
        return result.getEncoded(true);
    }

    private static byte[][] generateKeyPair(byte[] seed) {
        byte[] seckey = new byte[32];
        
        int attempts = 0;
        while (attempts < 100) {
            byte[] hash = sha256(seed);
            System.arraycopy(hash, 0, seckey, 0, 32);
            
            BigInteger d = new BigInteger(1, seckey);
            if (d.compareTo(BigInteger.ONE) >= 0 && d.compareTo(ORDER) < 0) {
                break;
            }
            
            seed = sha256(concat(new byte[32], hash));
            attempts++;
        }
        
        ECPoint Q = G.multiply(new BigInteger(1, seckey)).normalize();
        byte[] pubkey = Q.getEncoded(true);
        
        return new byte[][] { pubkey, seckey };
    }

    private static String generateAddress(byte[] publicKeyBytes) {
        // RIPEMD160(SHA256(SHA256(pubkey)))
        byte[] sha256_1 = sha256(publicKeyBytes);
        byte[] sha256_2 = sha256(sha256_1);
        
        RIPEMD160Digest ripeMd160 = new RIPEMD160Digest();
        ripeMd160.update(sha256_2, 0, sha256_2.length);
        byte[] ripeMd160Hash = new byte[20];
        ripeMd160.doFinal(ripeMd160Hash, 0);
        
        // Format: Key(20) + Version(0x00) + SHA256(Key || Version)[:4]
        // Skycoin uses version byte 0x00
        byte version = 0x00;
        
        byte[] keyAndVersion = new byte[21];
        System.arraycopy(ripeMd160Hash, 0, keyAndVersion, 0, 20);
        keyAndVersion[20] = version;
        
        byte[] checksum = sha256(keyAndVersion);
        
        byte[] addressBytes = new byte[25];
        System.arraycopy(keyAndVersion, 0, addressBytes, 0, 21);
        System.arraycopy(checksum, 0, addressBytes, 21, 4);
        
        return Base58.encode(addressBytes);
    }

    private static byte[] sha256(byte[] input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(input);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 failed", e);
        }
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] result = new byte[a.length + b.length];
        System.arraycopy(a, 0, result, 0, a.length);
        System.arraycopy(b, 0, result, a.length, b.length);
        return result;
    }

    public String getAddress() {
        return address;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public String getPrivateKey() {
        return privateKey;
    }

    public String getSeed() {
        return seed;
    }
}
