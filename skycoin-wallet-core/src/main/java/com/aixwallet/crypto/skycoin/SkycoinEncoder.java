package com.aixwallet.crypto.skycoin;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;

public class SkycoinEncoder {

    public static byte[] serializeTransaction(SkycoinTransaction.Transaction tx) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try {
            // Write Length (uint32) - will update later
            baos.write(0x00);
            baos.write(0x00);
            baos.write(0x00);
            baos.write(0x00);

            // Write Type (uint8)
            baos.write(0x00);

            // Write InnerHash (32 bytes)
            byte[] innerHashBytes = hexToBytes(tx.innerHash);
            baos.write(innerHashBytes);

            // Write Sigs ([]cipher.Sig - 65 bytes each)
            writeUint32LE(tx.sigs.size(), baos);
            for (String sigHex : tx.sigs) {
                byte[] sigBytes = hexToBytes(sigHex);
                baos.write(sigBytes);
            }

            // Write In ([]cipher.SHA256 - 32 bytes each)
            writeUint32LE(tx.inputs.size(), baos);
            for (String inputHex : tx.inputs) {
                byte[] inputBytes = hexToBytes(inputHex);
                baos.write(inputBytes);
            }

            // Write Out ([]TransactionOutput)
            writeUint32LE(tx.outputs.size(), baos);
            for (SkycoinTransaction.TransactionOutput output : tx.outputs) {
                byte[] addrBytes = decodeBase58Address(output.address);
                baos.write(addrBytes);
                writeUint64LE(output.coins, baos);
                writeUint64LE(output.hours, baos);
            }

            byte[] result = baos.toByteArray();

            // Update Length (first 4 bytes)
            writeUint32LE(result.length, result, 0);

            return result;
        } catch (IOException e) {
            throw new RuntimeException("Serialization failed", e);
        }
    }

    private static void writeUint32LE(int value, ByteArrayOutputStream baos) throws IOException {
        baos.write((byte) (value & 0xFF));
        baos.write((byte) ((value >> 8) & 0xFF));
        baos.write((byte) ((value >> 16) & 0xFF));
        baos.write((byte) ((value >> 24) & 0xFF));
    }

    private static void writeUint32LE(int value, byte[] buffer, int offset) {
        buffer[offset] = (byte) (value & 0xFF);
        buffer[offset + 1] = (byte) ((value >> 8) & 0xFF);
        buffer[offset + 2] = (byte) ((value >> 16) & 0xFF);
        buffer[offset + 3] = (byte) ((value >> 24) & 0xFF);
    }

    private static void writeUint64LE(long value, ByteArrayOutputStream baos) throws IOException {
        baos.write((byte) (value & 0xFF));
        baos.write((byte) ((value >> 8) & 0xFF));
        baos.write((byte) ((value >> 16) & 0xFF));
        baos.write((byte) ((value >> 24) & 0xFF));
        baos.write((byte) ((value >> 32) & 0xFF));
        baos.write((byte) ((value >> 40) & 0xFF));
        baos.write((byte) ((value >> 48) & 0xFF));
        baos.write((byte) ((value >> 56) & 0xFF));
    }

    private static byte[] hexToBytes(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            return new byte[0];
        }
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            int val = Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
            result[i] = (byte) val;
        }
        return result;
    }

    private static byte[] decodeBase58Address(String address) {
        return Base58.decode(address);
    }
}
