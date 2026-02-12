package com.aixwallet.wallet;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.aixwallet.network.SkycoinApiService;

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
        Log.d(TAG, "Starting transaction send process");
        Log.d(TAG, "From: " + fromAddress);
        Log.d(TAG, "To: " + toAddress);
        Log.d(TAG, "Amount: " + amountInDroplets + " droplets");

        callback.onProgress("Getting wallet balance...");
        
        // 获取余额和UTXO
        SkycoinApiService apiService = new SkycoinApiService();
        apiService.getUxOuts(fromAddress, new SkycoinApiService.UxOutsCallback() {
            @Override
            public void onSuccess(List<SkycoinApiService.UxOut> uxouts) {
                Log.d(TAG, "Got " + uxouts.size() + " UTXOs");
                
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
                Log.e(TAG, "Failed to get UTXOs: " + error);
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
            Log.d(TAG, "=== Using server API for transaction creation and signing ===");
            
            // 准备调用服务器API创建交易
            JSONObject requestBody = new JSONObject();
            
            // 设置小时选择参数
            JSONObject hoursSelection = new JSONObject();
            hoursSelection.put("type", "auto");
            hoursSelection.put("mode", "share");
            requestBody.put("hours_selection", hoursSelection);
            
            // 设置钱包参数
            JSONObject walletParams = new JSONObject();
            walletParams.put("id", "default"); // 使用默认钱包ID
            walletParams.put("password", ""); // 空密码（服务器钱包）
            
            // 添加要使用的UTXO
            JSONArray uxoutsArray = new JSONArray();
            for (SkycoinApiService.UxOut uxOut : selectedUtxos) {
                uxoutsArray.put(uxOut.hash);
            }
            walletParams.put("unspents", uxoutsArray);
            
            requestBody.put("wallet", walletParams);
            
            // 设置收款地址和金额
            JSONArray toArray = new JSONArray();
            JSONObject receiver = new JSONObject();
            receiver.put("address", toAddress);
            receiver.put("coins", String.valueOf(amountToSend)); // 以最小单位发送
            toArray.put(receiver);
            requestBody.put("to", toArray);
            
            // 设置找零地址
            requestBody.put("change_address", fromAddress);
            
            Log.d(TAG, "Sending transaction creation request to server");
            Log.d(TAG, "Request body: " + requestBody.toString());
            
            // 调用服务器API创建交易
            Request request = new Request.Builder()
                .url("http://104.129.182.5:6789/AIX/wallet/transaction")
                .post(RequestBody.create(
                    requestBody.toString(), 
                    MediaType.parse("application/json")
                ))
                .build();
            
            httpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Failed to create transaction on server", e);
                    mainHandler.post(() -> callback.onError("Failed to create transaction: " + e.getMessage()));
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String responseBody = response.body().string();
                        Log.d(TAG, "Server response: " + responseBody);
                        
                        if (!response.isSuccessful()) {
                            Log.e(TAG, "Server returned error: " + response.code() + " - " + responseBody);
                            mainHandler.post(() -> callback.onError("Server error: " + response.code()));
                            return;
                        }
                        
                        JSONObject responseJson = new JSONObject(responseBody);
                        String encodedTransaction = responseJson.getString("encoded_transaction");
                        
                        Log.d(TAG, "Transaction created successfully by server");
                        Log.d(TAG, "Encoded transaction: " + encodedTransaction);
                        
                        // 直接注入交易
                        injectTransaction(encodedTransaction, callback);
                        
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing server response", e);
                        mainHandler.post(() -> callback.onError("Error processing response: " + e.getMessage()));
                    }
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to prepare transaction request", e);
            callback.onError("Failed to prepare transaction: " + e.getMessage());
        }
    }
    
    private void injectTransaction(String encodedTransaction, TransactionCallback callback) {
        try {
            Log.d(TAG, "Injecting transaction via server API");
            
            JSONObject requestBody = new JSONObject();
            requestBody.put("rawtx", encodedTransaction);
            
            Request request = new Request.Builder()
                .url("http://104.129.182.5:6789/AIX/injectTransaction")
                .post(RequestBody.create(
                    requestBody.toString(),
                    MediaType.parse("application/json")
                ))
                .build();
            
            httpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Failed to inject transaction", e);
                    mainHandler.post(() -> callback.onError("Failed to inject transaction: " + e.getMessage()));
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String responseBody = response.body().string();
                        Log.d(TAG, "Injection response: " + responseBody);
                        
                        if (!response.isSuccessful()) {
                            Log.e(TAG, "Injection failed: " + response.code() + " - " + responseBody);
                            mainHandler.post(() -> callback.onError("Injection failed: " + response.code() + " - " + responseBody));
                            return;
                        }
                        
                        JSONObject responseJson = new JSONObject(responseBody);
                        String txid = responseJson.getString("txid");
                        
                        // 成功注入
                        mainHandler.post(() -> {
                            callback.onSuccess("Transaction injected successfully!");
                        });
                        
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing injection response", e);
                        mainHandler.post(() -> callback.onError("Error processing injection: " + e.getMessage()));
                    }
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to prepare injection request", e);
            callback.onError("Failed to prepare injection: " + e.getMessage());
        }
    }
}
