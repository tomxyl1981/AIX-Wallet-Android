package com.aixwallet.wallet;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.aixwallet.network.SkycoinApiService;
import com.aixwallet.crypto.skycoin.SkycoinTransaction;
import com.aixwallet.crypto.skycoin.SkycoinEncoder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class TransactionSender {
    private static final String TAG = "TransactionSender";
    private final WalletManager walletManager;
    private final Handler mainHandler;
    private final Context context;
    private final OkHttpClient httpClient;

    public interface TransactionCallback {
        void onProgress(String message);
        void onSuccess(String txid);
        void onError(String error);
    }

    public interface DebugCallback {
        void onDebug(String message);
    }

    private DebugCallback debugCallback;

    public void setDebugCallback(DebugCallback callback) {
        this.debugCallback = callback;
    }

    private void debug(String msg) {
        Log.d(TAG, msg);
        if (debugCallback != null) {
            mainHandler.post(() -> debugCallback.onDebug(msg));
        }
    }

    public TransactionSender(WalletManager walletManager, Context context) {
        this.walletManager = walletManager;
        this.context = context;
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public void sendTransaction(String fromAddress, String toAddress, long amountInDroplets, 
                               TransactionCallback callback) {
        debug("=== Starting transaction send process ===");
        debug("FROM: " + fromAddress);
        debug("TO: " + toAddress);
        debug("AMOUNT: " + amountInDroplets + " droplets");

        callback.onProgress("Getting wallet balance...");
        
        // 获取余额和UTXO
        SkycoinApiService apiService = new SkycoinApiService();
        apiService.getUxOuts(fromAddress, new SkycoinApiService.UxOutsCallback() {
            @Override
            public void onSuccess(List<SkycoinApiService.UxOut> uxouts) {
                debug("Got " + uxouts.size() + " UTXOs");
                
                callback.onProgress("Selecting UTXOs...");
                
                // 选择合适的UTXO
                List<SkycoinApiService.UxOut> selectedUtxos = selectUtxos(uxouts, amountInDroplets);
                
                if (selectedUtxos.isEmpty()) {
                    callback.onError("Insufficient funds");
                    return;
                }
                
                long totalSelected = 0;
                for (SkycoinApiService.UxOut ux : selectedUtxos) {
                    totalSelected += ux.coins;
                }
                
                Log.d(TAG, "Selected " + selectedUtxos.size() + " UTXOs totaling " + totalSelected);
                
                callback.onProgress("Creating transaction on server...");
                
                // 使用服务器API创建和注入交易
                buildAndSignTransaction(selectedUtxos, fromAddress, toAddress, amountInDroplets, callback);
            }

            @Override
            public void onError(String error) {
                debug("ERROR: Failed to get UTXOs: " + error);
                callback.onError("Failed to get UTXOs: " + error);
            }
        });
    }

    private List<SkycoinApiService.UxOut> selectUtxos(List<SkycoinApiService.UxOut> uxouts, long targetAmount) {
        List<SkycoinApiService.UxOut> selected = new ArrayList<>();
        long total = 0;
        
        // 简单的贪婪算法：选择足够覆盖目标金额的UTXO
        for (SkycoinApiService.UxOut ux : uxouts) {
            if (total >= targetAmount) {
                break;
            }
            selected.add(ux);
            total += ux.coins;
        }
        
        return selected;
    }

    private void buildAndSignTransaction(List<SkycoinApiService.UxOut> selectedUtxos, String fromAddress, 
                                       String toAddress, long amountToSend, TransactionCallback callback) {
        try {
            debug("=== Building transaction binary ===");
            
            // 创建交易对象
            SkycoinTransaction.Transaction tx = new SkycoinTransaction.Transaction();
            
            // 添加输入
            for (SkycoinApiService.UxOut uxOut : selectedUtxos) {
                tx.inputs.add(uxOut.hash);
            }
            
            // 计算总输入金额
            long totalInput = 0;
            for (SkycoinApiService.UxOut uxOut : selectedUtxos) {
                totalInput += uxOut.coins;
            }
            
            // 添加输出：收款地址
            tx.outputs.add(new SkycoinTransaction.TransactionOutput(toAddress, amountToSend, 1));
            
            // 添加找零输出
            long changeAmount = totalInput - amountToSend;
            if (changeAmount > 0) {
                tx.outputs.add(new SkycoinTransaction.TransactionOutput(fromAddress, changeAmount, 0));
            }
            
            // 计算inner hash
            byte[] innerHashBytes = tx.hashInner();
            tx.innerHash = bytesToHex(innerHashBytes);
            
            debug("INNER HASH: " + tx.innerHash);
            
            // 获取钱包私钥并签名
            String privateKey = getWalletPrivateKey(fromAddress);
            if (privateKey == null || privateKey.isEmpty()) {
                debug("ERROR: Could not get private key for address: " + fromAddress);
                callback.onError("Could not get private key for signing");
                return;
            }
            
            debug("SIGNING with private key...");
            
            // 对每个输入签名
            for (int i = 0; i < tx.inputs.size(); i++) {
                String inputHash = tx.inputs.get(i);
                byte[] inputHashBytes = hexToBytes(inputHash);
                byte[] hashToSign = addSHA256(innerHashBytes, inputHashBytes);
                String signature = SkycoinTransaction.signHash(hashToSign, privateKey);
                tx.sigs.add(signature);
                debug("SIG[" + i + "]: " + signature.substring(0, Math.min(20, signature.length())) + "...");
            }
            
            // 序列化交易
            byte[] serializedTx = tx.serialize();
            String rawtxHex = bytesToHex(serializedTx);
            
            debug("SERIALIZED TX (hex): " + rawtxHex);
            debug("TX LENGTH: " + serializedTx.length + " bytes");
            
            // 注入交易 - 用 form-urlencoded 格式
            String formBody = "rawtx=" + rawtxHex;
            
            debug("=== Injecting transaction ===");
            debug("POST URL: http://104.129.182.5:6789/AIX/injectTransaction");
            debug("POST BODY: rawtx=" + rawtxHex.substring(0, Math.min(100, rawtxHex.length())) + "...");
            
            Request request = new Request.Builder()
                .url("http://104.129.182.5:6789/AIX/injectTransaction")
                .post(RequestBody.create(
                    formBody, 
                    MediaType.parse("application/x-www-form-urlencoded")
                ))
                .build();
            
            httpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    debug("ERROR: Failed to inject transaction: " + e.getMessage());
                    mainHandler.post(() -> callback.onError("Failed to inject transaction: " + e.getMessage()));
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String responseBody = response.body().string();
                        debug("RESPONSE: " + responseBody);
                        
                        if (!response.isSuccessful()) {
                            debug("ERROR: Server returned " + response.code());
                            mainHandler.post(() -> callback.onError("Server error: " + response.code() + " - " + responseBody));
                            return;
                        }
                        
                        debug("SUCCESS: Transaction injected");
                        mainHandler.post(() -> callback.onSuccess(responseBody));
                        
                    } catch (Exception e) {
                        debug("ERROR: Processing response: " + e.getMessage());
                        mainHandler.post(() -> callback.onError("Error processing response: " + e.getMessage()));
                    }
                }
            });
            
        } catch (Exception e) {
            debug("ERROR: Failed to build transaction: " + e.getMessage());
            e.printStackTrace();
            callback.onError("Failed to build transaction: " + e.getMessage());
        }
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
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
    
    private static byte[] addSHA256(byte[] a, byte[] b) {
        byte[] combined = new byte[a.length + b.length];
        System.arraycopy(a, 0, combined, 0, a.length);
        System.arraycopy(b, 0, combined, a.length, b.length);
        return sha256(combined);
    }
    
    private static byte[] sha256(byte[] data) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            return digest.digest(data);
        } catch (Exception e) {
            return new byte[32];
        }
    }
    
    private String getWalletPrivateKey(String address) {
        // 从WalletManager获取当前钱包的私钥
        // 注意：由于之前交换了privateKey和publicKey的存储，
        // 私钥实际上存储在publicKey字段中
        try {
            Wallet wallet = walletManager.getCurrentWallet();
            if (wallet == null) {
                debug("ERROR: No current wallet");
                return null;
            }
            // 私钥存储在publicKey字段（因为交换了）
            String privateKey = wallet.getPublicKey();
            debug("Got private key from wallet: " + (privateKey != null ? privateKey.substring(0, Math.min(10, privateKey.length())) + "..." : "null"));
            return privateKey;
        } catch (Exception e) {
            debug("ERROR getting private key: " + e.getMessage());
            return null;
        }
    }
}
