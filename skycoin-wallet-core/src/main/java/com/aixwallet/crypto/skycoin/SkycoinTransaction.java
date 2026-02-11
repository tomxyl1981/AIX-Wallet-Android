package com.aixwallet.crypto.skycoin;

import org.bouncycastle.crypto.digests.RIPEMD160Digest;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.asn1.sec.SECNamedCurves;
import org.bouncycastle.math.ec.ECCurve;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.encoders.Hex;

import java.math.BigInteger;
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

        for (int i = 0; i < uxouts.size(); i++) {
            byte[] uxHashBytes = uxouts.get(i).hashBytes();
            byte[] hashToSign = addSHA256(innerHashBytes, uxHashBytes);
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
            BigInteger order = params.getN();

            BigInteger d = new BigInteger(1, privateKeyBytes);
            if (d.compareTo(BigInteger.ONE) < 0 || d.compareTo(order) >= 0) {
                throw new IllegalArgumentException("Invalid private key");
            }

            BigInteger[] sig = secp256k1Sign(hash, privateKeyBytes);

            byte[] rBytes = trimLeadingZeros(sig[0].toByteArray());
            byte[] sBytes = trimLeadingZeros(sig[1].toByteArray());

            byte[] sigBytes = new byte[65];
            int rOffset = rBytes.length < 32 ? 32 - rBytes.length : 0;
            int sOffset = sBytes.length < 32 ? 32 - sBytes.length : 0;
            System.arraycopy(rBytes, Math.max(0, rBytes.length - 32), sigBytes, rOffset, Math.min(32, rBytes.length));
            System.arraycopy(sBytes, Math.max(0, sBytes.length - 32), sigBytes, 32 + sOffset, Math.min(32, sBytes.length));
            sigBytes[64] = 0;

            return bytesToHex(sigBytes);
        } catch (Exception e) {
            throw new RuntimeException("Signing failed", e);
        }
    }

    private static BigInteger[] secp256k1Sign(byte[] hash, byte[] privateKey) {
        X9ECParameters params = SECNamedCurves.getByName("secp256k1");
        ECCurve curve = params.getCurve();
        ECPoint G = params.getG();
        BigInteger n = params.getN();
        BigInteger d = new BigInteger(1, privateKey);

        BigInteger e = new BigInteger(1, hash);

        BigInteger r = BigInteger.ZERO;
        BigInteger s = BigInteger.ONE;

        while (r.equals(BigInteger.ZERO) || s.equals(BigInteger.ZERO)) {
            BigInteger k = new BigInteger(n.bitLength(), new java.security.SecureRandom());
            while (k.compareTo(BigInteger.ONE) < 0 || k.compareTo(n) >= 0) {
                k = new BigInteger(n.bitLength(), new java.security.SecureRandom());
            }

            ECPoint point = G.multiply(k).normalize();
            r = point.getXCoord().toBigInteger().mod(n);

            BigInteger kInv = k.modInverse(n);
            s = kInv.multiply(e.add(d.multiply(r))).mod(n);
        }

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
