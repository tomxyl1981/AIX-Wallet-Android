package com.aixwallet.wallet;

import android.util.Log;

import com.aixwallet.crypto.skycoin.Base58;
import com.aixwallet.crypto.skycoin.GoCrypto;
import com.aixwallet.crypto.skycoin.SkycoinTransaction;
import com.aixwallet.network.SkycoinApiService;
import com.aixwallet.network.SkycoinApiService.UxOut;

import org.json.JSONObject;

import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class TransactionSender {

    private static final String TAG = "TransactionSender";
    private static final String INJECT_URL = "http://104.129.182.5:6789/AIX/injectTransaction";

    private OkHttpClient httpClient;

    public interface SendCallback {
        void onSuccess(String txid);
        void onError(String error);
        void onErrorDetailed(String error, String debugInfo);
        void onProgress(String status);
    }

    public TransactionSender() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public void sendAix(String toAddress, double amount, String password, WalletManager walletManager, SendCallback callback) {
        Log.d(TAG, "Starting send: " + amount + " AIX to " + toAddress);

        if (toAddress == null || toAddress.isEmpty()) {
            callback.onErrorDetailed("Empty toAddress", "Validation error: toAddress is null or empty");
            return;
        }

        Wallet wallet = walletManager.getCurrentWallet();
        if (wallet == null) {
            callback.onErrorDetailed("No wallet loaded", "WalletManager returned null for current wallet");
            return;
        }

        String privateKey = wallet.getPrivateKeyRevealed(password);
        String fromAddress = wallet.getAddress();

        if (privateKey.startsWith("Error:")) {
            callback.onErrorDetailed("Failed to decrypt wallet", privateKey);
            return;
        }

        if (privateKey == null || privateKey.length() != 64) {
            String debugInfo = "Private key validation failed\nLength: " + (privateKey != null ? privateKey.length() : 0) + "\nExpected: 64";
            callback.onErrorDetailed("Invalid private key format", debugInfo);
            return;
        }

        long amountInDroplets = (long) (amount * 1000000);
        Log.d(TAG, "Amount in droplets: " + amountInDroplets);
        Log.d(TAG, "From address: " + fromAddress);
        Log.d(TAG, "To address: " + toAddress);
        Log.d(TAG, "Private key length: " + privateKey.length());

        callback.onProgress("Fetching unspent outputs...");

        SkycoinApiService apiService = new SkycoinApiService();
        apiService.getUxOuts(fromAddress, new SkycoinApiService.UxOutsCallback() {
            @Override
            public void onSuccess(List<UxOut> uxouts) {
                if (uxouts.isEmpty()) {
                    callback.onErrorDetailed("No unspent outputs found", "Address: " + fromAddress + "\nAPI returned empty list");
                    return;
                }

                Log.d(TAG, "Found " + uxouts.size() + " UxOuts");

                try {
                    long totalCoins = 0;
                    Log.d(TAG, "=== API Returned " + uxouts.size() + " UXOuts ===");
                    for (int i = 0; i < uxouts.size(); i++) {
                        UxOut ux = uxouts.get(i);
                        Log.d(TAG, "UXOut[" + i + "]:");
                        Log.d(TAG, "  hash: " + ux.hash);
                        Log.d(TAG, "  address: " + ux.address);
                        Log.d(TAG, "  coins: " + ux.coins + " (" + (ux.coins / 1000000.0) + " AIX)");
                        Log.d(TAG, "  hours: " + ux.hours);
                        Log.d(TAG, "  srcTransaction: " + ux.srcTransaction);
                        totalCoins += ux.coins;
                    }
                    Log.d(TAG, "Total coins: " + totalCoins + " (" + (totalCoins / 1000000.0) + " AIX)");

                    if (totalCoins < amountInDroplets) {
                        String debugInfo = "Balance check failed\nTotal coins: " + totalCoins + " droplets (" + (totalCoins / 1000000.0) + " AIX)\n" +
                                "Required: " + amountInDroplets + " droplets (" + amount + " AIX)\n" +
                                "Address: " + fromAddress;
                        callback.onErrorDetailed("Insufficient balance", debugInfo);
                        return;
                    }

                    callback.onProgress("Building transaction...");

                    // 使用标准化的交易工具创建交易
                    Log.d(TAG, "=== Using Standardized Transaction Creation ===");
                    
                    // 直接使用UxOut对象
                    java.util.List<UxOut> uxoutsUsed = new java.util.ArrayList<>();
                    
                    long sumCoins = 0;
                    Log.d(TAG, "=== Selecting UXOuts (target: " + amountInDroplets + " droplets) ===");
                    for (int i = 0; i < uxouts.size(); i++) {
                        UxOut ux = uxouts.get(i);
                        if (sumCoins >= amountInDroplets) {
                            Log.d(TAG, "Reached target amount, stopping selection");
                            break;
                        }
                        
                        // Verify UXOut address matches fromAddress (critical!)
                        Log.d(TAG, "Checking UXOut[" + i + "]: address=" + ux.address + ", expected=" + fromAddress);
                        if (!ux.address.equals(fromAddress)) {
                            Log.w(TAG, "  SKIP: Address mismatch! " + ux.address + " != " + fromAddress);
                            continue;
                        }
                        
                        Log.d(TAG, "  SELECT: Address matches");
                        uxoutsUsed.add(ux);
                        sumCoins += ux.coins;
                        Log.d(TAG, "Added UXOut: " + ux.hash + " (" + ux.coins + " droplets), accumulated: " + sumCoins);
                    }

                    Log.d(TAG, "=== Selection Result ===");
                    Log.d(TAG, "Selected " + uxoutsUsed.size() + " UXOuts");
                    for (int i = 0; i < uxoutsUsed.size(); i++) {
                        UxOut ux = uxoutsUsed.get(i);
                        Log.d(TAG, "  UXOut[" + i + "]: hash=" + ux.hash + ", address=" + ux.address + ", coins=" + ux.coins);
                    }
                    Log.d(TAG, "Total amount: " + sumCoins + " droplets (" + (sumCoins / 1000000.0) + " AIX)");
                    
                    // 转换为标准化格式
                    java.util.List<com.aixwallet.utils.TransactionUtils.StandardUxOut> standardInputs = 
                        new java.util.ArrayList<>();
                    
                    for (UxOut ux : uxoutsUsed) {
                        // 修复：确保UXOut ID正确传递
                        String uxid = ux.hash;
                        if (uxid == null || uxid.isEmpty()) {
                            // 如果ux.hash为空，使用计算的哈希值
                            uxid = ux.hashHex();
                            Log.w(TAG, "UXOut hash is empty, using calculated hash: " + uxid);
                        }
                        
                        com.aixwallet.utils.TransactionUtils.StandardUxOut standardUx = 
                            new com.aixwallet.utils.TransactionUtils.StandardUxOut(
                                uxid,              // 修复：确保UXOut ID不为空
                                ux.address,
                                ux.coins,
                                ux.hours,
                                ux.srcTransaction
                            );
                        standardInputs.add(standardUx);
                        Log.d(TAG, "Added UXOut: " + uxid + " (" + ux.coins + " droplets)");
                    }
                    
                    if (standardInputs.isEmpty()) {
                        callback.onErrorDetailed("No valid UXOuts found", 
                            "All UXOuts from API have mismatched addresses.\n" +
                            "Expected: " + fromAddress + "\n" +
                            "API returned: " + uxouts.size() + " UXOuts");
                        return;
                    }

                    // 创建标准化请求
                    com.aixwallet.utils.TransactionUtils.StandardTransactionRequest request = 
                        new com.aixwallet.utils.TransactionUtils.StandardTransactionRequest(
                            standardInputs,
                            toAddress,
                            amountInDroplets,
                            fromAddress,  // change address
                            0,            // change hours
                            privateKey
                        );
                    
                    // 验证请求
                    com.aixwallet.utils.TransactionUtils.ValidationResult validation = request.validate();
                    if (!validation.isValid) {
                        callback.onErrorDetailed("Transaction validation failed", 
                            "Validation errors: " + validation.getErrorMessage());
                        return;
                    }
                    
                    Log.d(TAG, "Validation passed, creating transaction...");
                    
                    // 创建标准化交易 - 使用精确匹配的签名实现
                    com.aixwallet.utils.TransactionUtils.StandardTransactionResponse response = 
                        com.aixwallet.utils.TransactionUtils.createStandardTransactionWithPreciseSignature(request);
                    
                    if (!response.success) {
                        callback.onErrorDetailed("Transaction creation failed", 
                            "Error: " + response.errorMessage);
                        return;
                    }
                    
                    // 验证响应一致性
                    if (!com.aixwallet.utils.TransactionUtils.validateTransactionConsistency(request, response)) {
                        callback.onErrorDetailed("Transaction validation failed", 
                            "Created transaction failed consistency checks");
                        return;
                    }
                    
                    Log.d(TAG, "✅ Transaction created successfully!");
                    Log.d(TAG, "Raw transaction length: " + response.transactionLength);
                    Log.d(TAG, "Transaction ID: " + response.transactionId);
                    Log.d(TAG, "Signatures generated: " + response.signatures.size());
                    
                    // 显示签名信息（用于调试）
                    for (int i = 0; i < response.signatures.size(); i++) {
                        String sig = response.signatures.get(i);
                        Log.d(TAG, "Signature[" + i + "]: " + sig.substring(0, 32) + "...");
                        if (sig.length() >= 130) {
                            Log.d(TAG, "  Recovery byte: " + sig.substring(128, 130));
                        }
                    }
                    
                    callback.onProgress("Broadcasting transaction...");
                    
                    // 广播交易
                    broadcastTransaction(response.rawTransaction, callback);

                } catch (Exception e) {
                    Log.e(TAG, "Failed to create transaction", e);
                    String debugInfo = "Transaction creation failed\n" + e.toString() + "\n";
                    for (StackTraceElement element : e.getStackTrace()) {
                        debugInfo += "  at " + element.toString() + "\n";
                    }
                    callback.onErrorDetailed("Failed to create transaction: " + e.getMessage(), debugInfo);
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Failed to get uxouts: " + error);
                String debugInfo = "URL: http://104.129.182.5:6789/AIX/getOutputs\nError: " + error;
                callback.onErrorDetailed("Failed to get unspent outputs", debugInfo);
            }
        });
    }

    private String createCompleteTransactionWithJNI(List<UxOut> uxouts, String toAddress,
                                                    long amount, String changeAddress, long changeHours,
                                                    long totalCoins, String privateKey) {
        try {
            // Format UXOuts data: uxid,address,coins,hours,srcTx;...
            // Note: First field must be uxid (UXOut hash), this is what the server uses as input hash
            StringBuilder uxoutsData = new StringBuilder();
            Log.d(TAG, "=== Building UXOuts Data for JNI ===");
            for (int i = 0; i < uxouts.size(); i++) {
                if (i > 0) uxoutsData.append(";");
                UxOut ux = uxouts.get(i);
                // Format: uxid,address,coins,hours,srcTx (5 fields!)
                String uxData = ux.hash + "," + ux.address + "," + ux.coins + "," + ux.hours + "," + ux.srcTransaction;
                uxoutsData.append(uxData);
                Log.d(TAG, "UXOut[" + i + "] data: " + uxData);
                Log.d(TAG, "  hash (uxid): " + ux.hash);
            }

            Log.d(TAG, "=== Calling Go JNI ===");
            Log.d(TAG, "uxoutsData length: " + uxoutsData.length());
            Log.d(TAG, "uxoutsData: " + uxoutsData.toString());
            Log.d(TAG, "toAddress: " + toAddress);
            Log.d(TAG, "amount: " + amount);
            Log.d(TAG, "changeAddress: " + changeAddress);
            Log.d(TAG, "changeHours: " + changeHours);
            Log.d(TAG, "privateKey: " + privateKey.substring(0, 16) + "...");

            // Call Go to create complete transaction (includes UXOut hash calculation, signing, etc.)
            String result = GoCrypto.createTransaction(
                    uxoutsData.toString(),
                    toAddress,
                    String.valueOf(amount),
                    changeAddress,
                    String.valueOf(changeHours),
                    privateKey
            );

            if (result != null && result.contains("__DEBUG_INFO__")) {
                String[] parts = result.split("__DEBUG_INFO__", 2);
                String rawtx = parts[0].trim();
                String debugInfo = parts.length > 1 ? parts[1] : "";
                
                Log.d(TAG, "=== Go JNI Debug Info ===");
                for (String line : debugInfo.split("\n")) {
                    Log.d(TAG, line);
                }
                Log.d(TAG, "=========================");
                
                return rawtx;
            }
            
            Log.d(TAG, "JNI result: " + (result != null ? result.substring(0, Math.min(100, result.length())) + "..." : "null"));
            return result;

        } catch (Exception e) {
            Log.e(TAG, "JNI transaction creation failed", e);
            return null;
        }
    }

    private String addressToHex(String address) {
        // Convert Base58 address to hex
        try {
            byte[] decoded = Base58.decode(address);
            StringBuilder hex = new StringBuilder();
            for (byte b : decoded) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            Log.e(TAG, "Failed to encode address", e);
            return "";
        }
    }
    
    private void broadcastTransaction(String rawTransaction, SendCallback callback) {
        try {
            JSONObject injectReq = new JSONObject();
            injectReq.put("rawtx", rawTransaction);

            RequestBody body = RequestBody.create(
                    injectReq.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(INJECT_URL)
                    .post(body)
                    .build();

            httpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Broadcast failed", e);
                    String errorMsg = "Broadcast failed: " + e.getMessage();
                    String debugInfo = "URL: " + INJECT_URL + "\nError: " + e.toString();
                    callback.onErrorDetailed(errorMsg, debugInfo);
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String resp = response.body().string();
                        Log.d(TAG, "Inject response: " + resp);
                        if (response.isSuccessful()) {
                            JSONObject json = new JSONObject(resp);
                            String txid = json.optString("txid", "");
                            callback.onSuccess(txid);
                        } else {
                            String errorMsg = "Transaction failed (HTTP " + response.code() + ")";
                            String debugInfo = "URL: " + INJECT_URL + "\nHTTP Code: " + response.code() + "\nResponse: " + resp;
                            callback.onErrorDetailed(errorMsg, debugInfo);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Parse response failed", e);
                        callback.onErrorDetailed("Parse failed", e.toString());
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Broadcast preparation failed", e);
            callback.onErrorDetailed("Broadcast preparation failed", e.toString());
        }
    }
}
