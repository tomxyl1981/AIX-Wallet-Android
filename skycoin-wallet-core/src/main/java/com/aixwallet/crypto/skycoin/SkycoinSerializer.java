package com.aixwallet.crypto.skycoin;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

/**
 * Skycoin交易序列化器 - 与Go的encoder.Serialize()兼容
 * 
 * 序列化格式:
 * - 小端序 (Little-endian)
 * - uint32: 4 bytes
 * - uint64: 8 bytes  
 * - 数组: 无长度前缀
 * - Slice: 4字节长度前缀(uint32) + 数据
 */
public class SkycoinSerializer {
    
    private ByteArrayOutputStream output;
    
    public SkycoinSerializer() {
        this.output = new ByteArrayOutputStream();
    }
    
    /**
     * 序列化交易
     */
    public static byte[] serializeTransaction(SkycoinTransaction.Transaction tx) {
        SkycoinSerializer ser = new SkycoinSerializer();
        
        // Length (uint32) - 序列化后的总长度，暂时写0，最后回填
        int lengthPos = ser.output.size();
        ser.writeUint32(0);
        
        // Type (uint8)
        ser.writeUint8(tx.type);
        
        // InnerHash ([32]byte)
        ser.writeBytes(hexToBytes(tx.innerHash));
        
        // Sigs ([]Sig) - 4字节长度 + 签名数据
        ser.writeSliceOfBytes(tx.sigs);
        
        // In ([]SHA256) - 4字节长度 + 32字节哈希
        ser.writeSliceOfHashes(tx.inputs);
        
        // Out ([]TransactionOutput) - 4字节长度 + 输出数据
        ser.writeSliceOfOutputs(tx.outputs);
        
        byte[] result = ser.output.toByteArray();
        
        // 回填长度字段
        ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN).putInt(lengthPos, result.length);
        
        return result;
    }
    
    private void writeUint8(int value) {
        output.write(value & 0xFF);
    }
    
    private void writeUint32(long value) {
        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt((int) value);
        output.write(buffer.array(), 0, 4);
    }
    
    private void writeUint64(long value) {
        ByteBuffer buffer = ByteBuffer.allocate(8);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(value);
        output.write(buffer.array(), 0, 8);
    }
    
    private void writeBytes(byte[] data) {
        output.write(data, 0, data.length);
    }
    
    private void writeSliceOfBytes(List<String> items) {
        writeUint32(items.size());
        for (String item : items) {
            byte[] bytes = hexToBytes(item);
            writeBytes(bytes);
        }
    }
    
    private void writeSliceOfHashes(List<String> hashes) {
        writeUint32(hashes.size());
        for (String hash : hashes) {
            byte[] bytes = hexToBytes(hash);
            writeBytes(bytes);
        }
    }
    
    private void writeSliceOfOutputs(List<SkycoinTransaction.TransactionOutput> outputs) {
        writeUint32(outputs.size());
        for (SkycoinTransaction.TransactionOutput out : outputs) {
            // Address ([20]byte)
            byte[] addrBytes = decodeAddress(out.address);
            writeBytes(addrBytes);
            
            // Coins (uint64)
            writeUint64(out.coins);
            
            // Hours (uint64)
            writeUint64(out.hours);
        }
    }
    
    private static byte[] hexToBytes(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            return new byte[0];
        }
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }
    
    private static byte[] decodeAddress(String address) {
        // Skycoin地址是Base58编码，需要解码为20字节
        // 这里简化处理，实际需要Base58解码
        byte[] decoded = Base58.decode(address);
        // 取中间20字节（去掉版本字节和校验和）
        byte[] result = new byte[20];
        System.arraycopy(decoded, 1, result, 0, 20);
        return result;
    }
}
