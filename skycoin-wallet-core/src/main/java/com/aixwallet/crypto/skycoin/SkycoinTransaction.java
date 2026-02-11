package com.aixwallet.crypto.skycoin;

import org.bouncycastle.crypto.digests.RIPEMD160Digest;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.asn1.sec.SECNamedCurves;
import org.bouncycastle.math.ec.ECCurve;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.encoders.Hex;

import java.math.BigInteger;
import java.nio.ByteBuffer;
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
            byte[] bodyBytes = serializeBody();
            return sha256(sha256(bodyBytes));
        }

        public String hashHex() {
            return bytesToHex(hashBytes());
        }

        private byte[] serializeBody() {
            byte[] addrBytes = decodeBase58Address(address);
            byte[] srcTxBytes = hexToBytes(srcTransaction);

            // src_tx: 32 bytes (64 hex chars)
            // address: 25 bytes (1 ver + 20 hash + 4 checksum)
            // coins: 8 bytes
            // hours: 8 bytes
            // Total: 32 + 25 + 8 + 8 = 73 bytes
            ByteBuffer bb = ByteBuffer.allocate(73);
            bb.put(srcTxBytes);
            bb.put(addrBytes);
            bb.put(longToBytesLE(coins));
            bb.put(longToBytesLE(hours));
            return bb.array();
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
            byte[] inBytes = serializeInputs();
            byte[] outBytes = serializeOutputs();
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

        public byte[] serializeInputs() {
            ByteBuffer bb = ByteBuffer.allocate(inputs.size() * 32);
            for (String input : inputs) {
                bb.put(hexToBytes(input));
            }
            return bb.array();
        }

        public byte[] serializeOutputs() {
            int outputSize = outputs.size() * (21 + 8 + 8);
            ByteBuffer bb = ByteBuffer.allocate(outputSize);
            for (TransactionOutput output : outputs) {
                byte[] addrBytes = decodeBase58Address(output.address);
                bb.put(addrBytes);
                bb.put(longToBytesLE(output.coins));
                bb.put(longToBytesLE(output.hours));
            }
            return bb.array();
        }
    }

    public static Transaction createTransaction(
            List<UxBody> uxouts,
            String toAddress,
            long coinsToSend,
            String changeAddress,
            long changeHours,
            String privateKey) {

        Transaction tx = new Transaction();

        // Add outputs
        tx.outputs.add(new TransactionOutput(toAddress, coinsToSend, 0));

        long totalCoins = 0;
        for (UxBody ux : uxouts) {
            totalCoins += ux.coins;
            tx.inputs.add(bytesToHex(ux.hashBytes()));
        }

        // Add change output if needed
        long changeCoins = totalCoins - coinsToSend;
        if (changeCoins > 0) {
            tx.outputs.add(new TransactionOutput(changeAddress, changeCoins, changeHours));
        }

        // Calculate inner hash
        byte[] innerHashBytes = tx.hashInner();
        tx.innerHash = bytesToHex(innerHashBytes);

        // Sign each input
        for (int i = 0; i < uxouts.size(); i++) {
            byte[] uxHashBytes = uxouts.get(i).hashBytes();
            byte[] hashToSign = xorHashes(innerHashBytes, uxHashBytes);
            String signature = signHash(hashToSign, privateKey);
            tx.sigs.add(signature);
        }

        // Update length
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

            // Format: r (32 bytes) + s (32 bytes) + recovery byte (1 byte)
            byte[] rBytes = trimLeadingZeros(sig[0].toByteArray());
            byte[] sBytes = trimLeadingZeros(sig[1].toByteArray());

            ByteBuffer bb = ByteBuffer.allocate(64 + 1);
            for (int i = 0; i < 32; i++) {
                bb.put(i < rBytes.length ? rBytes[rBytes.length - 1 - i] : 0);
            }
            for (int i = 0; i < 32; i++) {
                bb.put(i < sBytes.length ? sBytes[sBytes.length - 1 - i] : 0);
            }
            bb.put((byte) 0); // Recovery byte (simplified)

            return bytesToHex(bb.array());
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

    private static byte[] xorHashes(String hash1Hex, String hash2Hex) {
        byte[] h1 = hexToBytes(hash1Hex);
        byte[] h2 = hexToBytes(hash2Hex);
        byte[] result = new byte[32];
        for (int i = 0; i < 32; i++) {
            result[i] = (byte) (h1[i] ^ h2[i]);
        }
        return result;
    }

    private static byte[] xorHashes(byte[] hash1, byte[] hash2) {
        byte[] result = new byte[32];
        for (int i = 0; i < 32; i++) {
            result[i] = (byte) (hash1[i] ^ hash2[i]);
        }
        return result;
    }

    public static byte[] sha256(byte[] input) {
        SHA256Digest digest = new SHA256Digest();
        digest.update(input, 0, input.length);
        byte[] result = new byte[32];
        digest.doFinal(result, 0);
        return result;
    }

    public static String sha256Hex(String input) {
        return bytesToHex(sha256(input.getBytes()));
    }

    public static String sha256Hex(byte[] input) {
        return bytesToHex(sha256(input));
    }

    public static byte[] ripemd160(byte[] input) {
        RIPEMD160Digest digest = new RIPEMD160Digest();
        digest.update(input, 0, input.length);
        byte[] result = new byte[20];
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
        ByteBuffer bb = ByteBuffer.allocate(8);
        bb.order(java.nio.ByteOrder.LITTLE_ENDIAN);
        bb.putLong(value);
        return bb.array();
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
