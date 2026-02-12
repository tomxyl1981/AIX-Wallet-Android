package com.aixwallet.wallet;

import android.util.Log;

import com.aixwallet.network.SkycoinApiService;
import com.aixwallet.network.SkycoinApiService.UxOut;

import org.json.JSONArray;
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
    private static final String GO_SIGN_URL = "http://192.168.1.72:6788/sign";
    private static final String INJECT_URL = "http://104.129.182.5:6789/AIX/injectTransaction";

    private SkycoinApiService apiService;
    private WalletManager walletManager;
    private OkHttpClient httpClient;

    public interface SendCallback {
        void onSuccess(String txid);
        void onError(String error);
        void onProgress(String status);
    }

    public TransactionSender(WalletManager walletManager) {
        this.walletManager = walletManager;
        this.apiService = new SkycoinApiService();
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public void sendAix(String toAddress, double amount, String password, SendCallback callback) {
        Log.d(TAG, "Starting send: " + amount + " AIX to " + toAddress);

        if (toAddress == null || toAddress.isEmpty()) {
            callback.onError("Empty toAddress");
            return;
        }

        Wallet wallet = walletManager.getCurrentWallet();
        if (wallet == null) {
            callback.onError("No wallet loaded");
            return;
        }

        String privateKey = wallet.getPrivateKeyRevealed(password);
        String fromAddress = wallet.getAddress();

        if (privateKey.startsWith("Error:")) {
            callback.onError("Failed to decrypt wallet: " + privateKey);
            return;
        }

        if (privateKey == null || privateKey.length() != 64) {
            callback.onError("Invalid private key format. Length: " + (privateKey != null ? privateKey.length() : 0));
            return;
        }

        long amountInDroplets = (long) (amount * 1000000);

        callback.onProgress("Fetching unspent outputs...");

        apiService.getUxOuts(fromAddress, new SkycoinApiService.UxOutsCallback() {
            @Override
            public void onSuccess(List<UxOut> uxouts) {
                if (uxouts.isEmpty()) {
                    callback.onError("No unspent outputs found");
                    return;
                }

                callback.onProgress("Signing transaction with Go service...");

                try {
                    long totalCoins = 0;
                    for (UxOut ux : uxouts) {
                        totalCoins += ux.coins;
                    }

                    if (totalCoins < amountInDroplets) {
                        callback.onError("Insufficient balance. Have: " + (totalCoins / 1000000.0) + " AIX, Need: " + amount + " AIX");
                        return;
                    }

                    JSONObject signRequest = new JSONObject();
                    signRequest.put("private_key", privateKey);
                    Log.d(TAG, "Private key length: " + privateKey.length());
                    Log.d(TAG, "Private key first 8 chars: " + privateKey.substring(0, Math.min(8, privateKey.length())));

                    // 只选择足够的UxOut来支付金额
                    long neededCoins = amountInDroplets;
                    JSONArray uxArray = new JSONArray();
                    for (UxOut ux : uxouts) {
                        if (neededCoins <= 0) break;
                        JSONObject uxObj = new JSONObject();
                        uxObj.put("hash", ux.hash);
                        uxObj.put("src_tx", ux.srcTransaction);
                        uxObj.put("address", ux.address);
                        uxObj.put("coins", String.valueOf(ux.coins));
                        uxObj.put("hours", ux.hours);
                        uxArray.put(uxObj);
                        neededCoins -= ux.coins;
                    }
                    signRequest.put("uxouts", uxArray);
                    Log.d(TAG, "Sending " + uxArray.length() + " UxOuts to Go service");

                    RequestBody body = RequestBody.create(
                            signRequest.toString(),
                            MediaType.parse("application/json")
                    );

                    Request request = new Request.Builder()
                            .url(GO_SIGN_URL)
                            .post(body)
                            .build();

                    httpClient.newCall(request).enqueue(new Callback() {
                        @Override
                        public void onFailure(Call call, IOException e) {
                            Log.e(TAG, "Go sign service failed", e);
                            callback.onError("Signing service failed: " + e.getMessage());
                        }

                        @Override
                        public void onResponse(Call call, Response response) throws IOException {
                            try {
                                String respBody = response.body().string();
                                if (!response.isSuccessful()) {
                                    callback.onError("Signing failed: " + respBody);
                                    return;
                                }

                                JSONObject signResp = new JSONObject(respBody);
                                String rawtx = signResp.getString("rawtx");
                                String txid = signResp.getString("txid");

                                Log.d(TAG, "Go signing successful: txid=" + txid);

                                callback.onProgress("Broadcasting transaction...");

                                JSONObject injectReq = new JSONObject();
                                injectReq.put("rawtx", rawtx);

                                RequestBody injectBody = RequestBody.create(
                                        injectReq.toString(),
                                        MediaType.parse("application/json")
                                );

                                Request injectReq2 = new Request.Builder()
                                        .url(INJECT_URL)
                                        .post(injectBody)
                                        .build();

                                httpClient.newCall(injectReq2).enqueue(new Callback() {
                                    @Override
                                    public void onFailure(Call call, IOException e) {
                                        Log.e(TAG, "Broadcast failed", e);
                                        callback.onError("Broadcast failed: " + e.getMessage());
                                    }

                                    @Override
                                    public void onResponse(Call call, Response response) throws IOException {
                                        try {
                                            String resp = response.body().string();
                                            if (response.isSuccessful()) {
                                                Log.d(TAG, "Transaction broadcasted successfully: " + resp);
                                                callback.onSuccess(txid);
                                            } else {
                                                Log.e(TAG, "Broadcast failed: " + resp);
                                                callback.onError("Transaction failed: " + resp);
                                            }
                                        } catch (Exception e) {
                                            callback.onError("Parse response failed: " + e.getMessage());
                                        }
                                    }
                                });

                            } catch (Exception e) {
                                Log.e(TAG, "Failed to parse sign response", e);
                                callback.onError("Signing failed: " + e.getMessage());
                            }
                        }
                    });

                } catch (Exception e) {
                    Log.e(TAG, "Failed to prepare transaction", e);
                    callback.onError("Failed to prepare transaction: " + e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Failed to get uxouts: " + error);
                callback.onError("Failed to get unspent outputs: " + error);
            }
        });
    }
}
