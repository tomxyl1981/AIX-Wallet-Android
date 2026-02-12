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
                    for (UxOut ux : uxouts) {
                        Log.d(TAG, "  UxOut: coins=" + ux.coins + ", hash=" + ux.hash.substring(0, 16) + "...");
                        totalCoins += ux.coins;
                    }
                    Log.d(TAG, "Total coins: " + totalCoins);

                    if (totalCoins < amountInDroplets) {
                        String debugInfo = "Balance check failed\nTotal coins: " + totalCoins + " droplets (" + (totalCoins / 1000000.0) + " AIX)\n" +
                                "Required: " + amountInDroplets + " droplets (" + amount + " AIX)\n" +
                                "Address: " + fromAddress;
                        callback.onErrorDetailed("Insufficient balance", debugInfo);
                        return;
                    }

                    callback.onProgress("Building transaction...");

                    // Build transaction using Java signing
                    List<SkycoinTransaction.UxBody> uxBodies = new java.util.ArrayList<>();
                    List<String> inputHashes = new java.util.ArrayList<>();
                    long sumCoins = 0;

                    for (UxOut ux : uxouts) {
                        if (sumCoins >= amountInDroplets) break;

                        inputHashes.add(ux.getApiHash());
                        uxBodies.add(new SkycoinTransaction.UxBody(
                                ux.srcTransaction,
                                ux.address,
                                ux.coins,
                                ux.hours
                        ));
                        sumCoins += ux.coins;
                    }

                    Log.d(TAG, "Using " + inputHashes.size() + " UxOuts for transaction");
                    Log.d(TAG, "Sum of selected UxOuts: " + sumCoins + " droplets");

                    long changeCoins = sumCoins - amountInDroplets;
                    long changeHours = 0;

                    SkycoinTransaction.Transaction tx = SkycoinTransaction.createTransaction(
                            inputHashes,
                            uxBodies,
                            toAddress,
                            amountInDroplets,
                            fromAddress,
                            changeHours,
                            privateKey
                    );

                    // Use JNI for serialization
                    String rawtx = serializeWithJNI(tx);
                    if (rawtx.isEmpty()) {
                        // Fallback to Java serialization
                        byte[] serialized = tx.serialize();
                        rawtx = SkycoinTransaction.bytesToHex(serialized);
                    }

                    Log.d(TAG, "Transaction created successfully");
                    Log.d(TAG, "Raw tx length: " + rawtx.length() + " chars");
                    Log.d(TAG, "Tx innerHash: " + tx.innerHash);
                    Log.d(TAG, "Sigs count: " + tx.sigs.size());

                    callback.onProgress("Broadcasting transaction...");

                    JSONObject injectReq = new JSONObject();
                    injectReq.put("rawtx", rawtx);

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

    private String serializeWithJNI(SkycoinTransaction.Transaction tx) {
        try {
            // Format: innerHashHex,sigsJson,inputsJson,outputsJson
            StringBuilder sigsJson = new StringBuilder();
            for (int i = 0; i < tx.sigs.size(); i++) {
                if (i > 0) sigsJson.append(",");
                sigsJson.append(tx.sigs.get(i));
            }

            StringBuilder inputsJson = new StringBuilder();
            for (int i = 0; i < tx.inputs.size(); i++) {
                if (i > 0) inputsJson.append(",");
                inputsJson.append(tx.inputs.get(i));
            }

            StringBuilder outputsJson = new StringBuilder();
            for (int i = 0; i < tx.outputs.size(); i++) {
                if (i > 0) outputsJson.append(";");
                SkycoinTransaction.TransactionOutput out = tx.outputs.get(i);
                String addrHex = addressToHex(out.address);
                outputsJson.append(addrHex).append(",").append(out.coins).append(",").append(out.hours);
            }

            String result = GoCrypto.serializeTransaction(
                    tx.innerHash,
                    sigsJson.toString(),
                    inputsJson.toString(),
                    outputsJson.toString()
            );

            Log.d(TAG, "JNI serialization result: " + (result.length() > 100 ? result.substring(0, 100) + "..." : result));
            return result;

        } catch (Exception e) {
            Log.e(TAG, "JNI serialization failed", e);
            return "";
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
}
