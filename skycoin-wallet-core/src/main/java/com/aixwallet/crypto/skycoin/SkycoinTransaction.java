package com.aixwallet.crypto.skycoin;

import org.bouncycastle.crypto.CipherParameters;
import org.bouncycastle.crypto.digests.RIPEMD160Digest;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.crypto.signers.ECDSASigner;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.asn1.sec.SECNamedCurves;
import org.bouncycastle.math.ec.ECAlgorithms;
import org.bouncycastle.math.ec.ECCurve;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.encoders.Hex;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public class SkycoinTransaction {

    public static class TransactionOutput {
        public String address;
        public long coins;
        public long hours;

        public TransactionOutput(String address, long coins, long hours) {
            this.address = address;
            this.coins = coins;
            this.hours = hours;
        }

        public byte[] serialize() {
            return SkycoinEncoder.serializeOutput(this);
        }
    }

    public static class UxBody {
        public String srcTransaction;
        public String address;
        public long coins;
        public long hours;

        public UxBody(String srcTransaction, String address, long coins, long hours) {
            this.srcTransaction = srcTransaction;
            this.address = address;
            this.coins = coins;
            this.hours = hours;
        }

        public byte[] hashBytes() {
            byte[] serialized = SkycoinEncoder.serializeUxBody(this);
            return sha256(sha256(serialized));
        }

        public String hashHex() {
            return bytesToHex(hashBytes());
        }
    }

    public static class Transaction {
        public long length;
        public byte type;
        public String innerHash;
        public List<String> sigs;
        public List<String> inputs;
        public List<TransactionOutput> outputs;

        public Transaction() {
            this.sigs = new ArrayList<>();
            this.inputs = new ArrayList<>();
            this.outputs = new ArrayList<>();
            this.type = 0;
        }

        public byte[] hashInner() {
            byte[] inBytes = SkycoinEncoder.serializeSliceOfSHA256(inputs);
            byte[] outBytes = SkycoinEncoder.serializeOutputs(outputs);
            byte[] combined = new byte[inBytes.length + outBytes.length];
            System.arraycopy(inBytes, 0, combined, 0, inBytes.length);
            System.arraycopy(outBytes, 0, combined, inBytes.length, outBytes.length);
            return sha256(combined);
        }

        public byte[] hash() {
            return sha256(serialize());
        }

        public byte[] serialize() {
            return SkycoinEncoder.serializeTransaction(this);
        }
    }

    public static Transaction createTransaction(
            List<String> inputHashes,
            List<UxBody> uxouts,
            String toAddress,
            long coinsToSend,
            String changeAddress,
            long changeHours,
            String privateKey) {

        Transaction tx = new Transaction();

        tx.outputs.add(new TransactionOutput(toAddress, coinsToSend, 0));

        long totalCoins = 0;
        for (String inputHash : inputHashes) {
            tx.inputs.add(inputHash);
        }
        for (UxBody ux : uxouts) {
            totalCoins += ux.coins;
        }

        long changeCoins = totalCoins - coinsToSend;
        if (changeCoins > 0) {
            tx.outputs.add(new TransactionOutput(changeAddress, changeCoins, changeHours));
        }

        byte[] innerHashBytes = tx.hashInner();
        tx.innerHash = bytesToHex(innerHashBytes);

        for (int i = 0; i < tx.inputs.size(); i++) {
            // Use input hash (same as Go: cipher.AddSHA256(innerHash, txn.In[i]))
            byte[] inputHashBytes = hexToBytes(tx.inputs.get(i));
            byte[] hashToSign = addSHA256(innerHashBytes, inputHashBytes);
            String signature = signHash(hashToSign, privateKey);
            tx.sigs.add(signature);
        }

        byte[] serialized = tx.serialize();
        tx.length = serialized.length;

        return tx;
    }

    public static String signHash(byte[] hash, String privateKeyHex) {
        try {
            byte[] privateKeyBytes = hexToBytes(privateKeyHex);

            X9ECParameters params = SECNamedCurves.getByName("secp256k1");
            ECCurve curve = params.getCurve();
            ECPoint G = params.getG();
            BigInteger n = params.getN();

            BigInteger d = new BigInteger(1, privateKeyBytes);
            if (d.compareTo(BigInteger.ONE) < 0 || d.compareTo(n) >= 0) {
                throw new IllegalArgumentException("Invalid private key");
            }

            BigInteger[] sig = secp256k1Sign(hash, privateKeyBytes);
            BigInteger r = sig[0];
            BigInteger s = sig[1];

            byte[] rBytes = r.toByteArray();
            byte[] sBytes = s.toByteArray();

            byte[] sigBytes = new byte[65];

            if (rBytes.length == 32) {
                System.arraycopy(rBytes, 0, sigBytes, 0, 32);
            } else if (rBytes.length < 32) {
                System.arraycopy(rBytes, 0, sigBytes, 32 - rBytes.length, rBytes.length);
            } else {
                System.arraycopy(rBytes, rBytes.length - 32, sigBytes, 0, 32);
            }

            if (sBytes.length == 32) {
                System.arraycopy(sBytes, 0, sigBytes, 32, 32);
            } else if (sBytes.length < 32) {
                System.arraycopy(sBytes, 0, sigBytes, 64 - sBytes.length, sBytes.length);
            } else {
                System.arraycopy(sBytes, sBytes.length - 32, sigBytes, 32, 32);
            }

            int recid = calculateRecoveryId(hash, r, s, d, params);
            sigBytes[64] = (byte) recid;

            return bytesToHex(sigBytes);
        } catch (Exception e) {
            throw new RuntimeException("Signing failed", e);
        }
    }

    private static int calculateRecoveryId(byte[] hash, BigInteger r, BigInteger s, BigInteger privateKey, X9ECParameters params) {
        ECPoint G = params.getG();
        BigInteger n = params.getN();
        
        for (int recid = 0; recid < 4; recid++) {
            try {
                // Calculate x = r + n * (recid / 2)
                BigInteger x = r;
                if ((recid & 2) != 0) {
                    x = x.add(n);
                }
                
                // Get y coordinate based on recid parity
                boolean yIsOdd = (recid & 1) != 0;
                
                // Try to decompress x to get point R
                ECPoint R = decompressKey(params.getCurve(), x, yIsOdd);
                if (R == null || R.isInfinity()) {
                    continue;
                }
                
                // Calculate Q = (R * s - G * hash) * r^-1
                BigInteger rInv = r.modInverse(n);
                BigInteger e = new BigInteger(1, hash);
                
                ECPoint sR = R.multiply(s);
                ECPoint eG = G.multiply(e);
                ECPoint sR_minus_eG = sR.subtract(eG);
                ECPoint Q = sR_minus_eG.multiply(rInv);
                
                if (Q.isInfinity()) {
                    continue;
                }
                
                // Verify Q * privateKey = R
                ECPoint Q_mul_priv = Q.multiply(privateKey);
                if (Q_mul_priv.equals(R)) {
                    return recid;
                }
            } catch (Exception e) {
                continue;
            }
        }
        
        return 0; // Fallback
    }
    
    private static ECPoint decompressKey(ECCurve curve, BigInteger x, boolean yBit) {
        try {
            byte[] xBytes = x.toByteArray();
            if (xBytes.length > 32) {
                byte[] tmp = new byte[32];
                System.arraycopy(xBytes, xBytes.length - 32, tmp, 0, 32);
                xBytes = tmp;
            } else if (xBytes.length < 32) {
                byte[] tmp = new byte[32];
                System.arraycopy(xBytes, 0, tmp, 32 - xBytes.length, xBytes.length);
                xBytes = tmp;
            }
            
            byte[] encoded = new byte[33];
            encoded[0] = (byte) (yBit ? 0x03 : 0x02);
            System.arraycopy(xBytes, 0, encoded, 1, 32);
            
            return curve.decodePoint(encoded);
        } catch (Exception e) {
            return null;
        }
    }

    private static BigInteger[] secp256k1Sign(byte[] hash, byte[] privateKey) {
        X9ECParameters ecParams = SECNamedCurves.getByName("secp256k1");
        org.bouncycastle.crypto.params.ECDomainParameters ecDomainParams = new org.bouncycastle.crypto.params.ECDomainParameters(
            ecParams.getCurve(),
            ecParams.getG(),
            ecParams.getN(),
            ecParams.getH(),
            ecParams.getSeed()
        );

        ECDSASigner signer = new ECDSASigner();
        BigInteger d = new BigInteger(1, privateKey);
        CipherParameters privKey = new org.bouncycastle.crypto.params.ECPrivateKeyParameters(d, ecDomainParams);
        signer.init(true, privKey);

        BigInteger[] sig = signer.generateSignature(hash);
        BigInteger r = sig[0];
        BigInteger s = sig[1];

        return new BigInteger[]{r, s};
    }

    private static byte[] addSHA256(byte[] a, byte[] b) {
        byte[] result = new byte[a.length + b.length];
        System.arraycopy(a, 0, result, 0, a.length);
        System.arraycopy(b, 0, result, a.length, b.length);
        return sha256(result);
    }

    public static byte[] sha256(byte[] input) {
        SHA256Digest digest = new SHA256Digest();
        digest.update(input, 0, input.length);
        byte[] result = new byte[32];
        digest.doFinal(result, 0);
        return result;
    }

    public static String bytesToHex(byte[] bytes) {
        return Hex.toHexString(bytes);
    }

    public static byte[] hexToBytes(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            return new byte[0];
        }
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            String byteStr = hex.substring(2 * i, 2 * i + 2);
            result[i] = (byte) Integer.parseInt(byteStr, 16);
        }
        return result;
    }

    public static byte[] longToBytesLE(long value) {
        byte[] result = new byte[8];
        result[0] = (byte) (value & 0xFF);
        result[1] = (byte) ((value >> 8) & 0xFF);
        result[2] = (byte) ((value >> 16) & 0xFF);
        result[3] = (byte) ((value >> 24) & 0xFF);
        result[4] = (byte) ((value >> 32) & 0xFF);
        result[5] = (byte) ((value >> 40) & 0xFF);
        result[6] = (byte) ((value >> 48) & 0xFF);
        result[7] = (byte) ((value >> 56) & 0xFF);
        return result;
    }

    public static byte[] decodeBase58Address(String address) {
        return Base58.decode(address);
    }

    public static String encodeBase58(byte[] data) {
        return Base58.encode(data);
    }

    private static byte[] trimLeadingZeros(byte[] bytes) {
        int i = 0;
        while (i < bytes.length - 1 && bytes[i] == 0) {
            i++;
        }
        byte[] result = new byte[bytes.length - i];
        System.arraycopy(bytes, i, result, 0, result.length);
        return result;
    }
}
