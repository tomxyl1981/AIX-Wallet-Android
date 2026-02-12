package com.aixwallet.network;

import android.util.Log;

import com.aixwallet.crypto.skycoin.SkycoinTransaction;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class SkycoinApiService {

    private static final String TAG = "SkycoinApiService";

    private static final String INJECT_TRANSACTION_URL = "http://104.129.182.5:6789/AIX/injectTransaction";

    private OkHttpClient httpClient;

    public SkycoinApiService() {
        httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public interface UxOutsCallback {
        void onSuccess(List<UxOut> uxouts);
        void onError(String error);
    }

    public interface TransactionCallback {
        void onSuccess(String txid);
        void onError(String error);
    }

    public static class UxOut {
        public String hash;
        public String address;
        public long coins;
        public long hours;
        public String srcTransaction;

        public static UxOut fromJson(JSONObject json) {
            UxOut ux = new UxOut();
            // 修复：API返回的字段名是"hash"而不是"uxid"
            ux.hash = json.optString("hash", "");
            ux.address = json.optString("address", "");
            ux.coins = parseCoins(json.optString("coins", "0"));
            ux.hours = json.optLong("calculated_hours", json.optLong("hours", 0));
            ux.srcTransaction = json.optString("src_tx", "");
            return ux;
        }

        private static long parseCoins(String coinsStr) {
            try {
                double coinsDouble = Double.parseDouble(coinsStr);
                long coins = (long) (coinsDouble * 1000000);
                if (coins < 0) {
                    Log.w(TAG, "Negative coins value: " + coinsStr);
                    return 0;
                }
                return coins;
            } catch (Exception e) {
                Log.e(TAG, "Failed to parse coins: " + coinsStr + ", error: " + e.getMessage());
                return 0;
            }
        }

        public byte[] hashBytes() {
            byte[] addrBytes = SkycoinTransaction.decodeBase58Address(address);
            // Address is 1 byte Version + 20 bytes Key = 21 bytes (no checksum for hash)
            byte[] addr21 = new byte[21];
            if (addrBytes.length >= 21) {
                System.arraycopy(addrBytes, 0, addr21, 0, 21);
            } else {
                System.arraycopy(addrBytes, 0, addr21, 0, Math.min(21, addrBytes.length));
            }

            byte[] srcTxBytes = SkycoinTransaction.hexToBytes(srcTransaction);
            byte[] coinsBytes = SkycoinTransaction.longToBytesLE(coins);
            byte[] hoursBytes = SkycoinTransaction.longToBytesLE(hours);

            byte[] bodyBytes = new byte[32 + 21 + 8 + 8];
            int pos = 0;
            System.arraycopy(srcTxBytes, 0, bodyBytes, pos, 32);
            pos += 32;
            System.arraycopy(addr21, 0, bodyBytes, pos, 21);
            pos += 21;
            System.arraycopy(coinsBytes, 0, bodyBytes, pos, 8);
            pos += 8;
            System.arraycopy(hoursBytes, 0, bodyBytes, pos, 8);

            return SkycoinTransaction.sha256(SkycoinTransaction.sha256(bodyBytes));
        }

        public String getApiHash() {
            return hash;
        }

        public String hashHex() {
            return SkycoinTransaction.bytesToHex(hashBytes());
        }
    }

    public void getUxOuts(String address, UxOutsCallback callback) {
        try {
            // 使用GET方法和查询参数，这是API支持的按地址过滤方式
            String url = "http://104.129.182.5:6789/AIX/getOutputs?addrs=" + address;

            Request request = new Request.Builder()
                    .url(url)
                    .get()  // 使用GET方法
                    .build();

            httpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Failed to get outputs", e);
                    if (callback != null) {
                        callback.onError("Failed to get outputs: " + e.getMessage());
                    }
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String responseBody = response.body().string();
                        if (response.isSuccessful()) {
                            // 解析UTXO响应（现在应该只包含指定地址的UTXO）
                            List<UxOut> uxouts = parseUxOutsDirectArray(responseBody);
                            Log.d(TAG, "API Service - Got " + uxouts.size() + " UTXOs for address " + address);
                            if (callback != null) {
                                callback.onSuccess(uxouts);
                            }
                        } else {
                            Log.e(TAG, "API error: " + responseBody);
                            if (callback != null) {
                                callback.onError("API error: " + responseBody);
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Failed to parse outputs", e);
                        if (callback != null) {
                            callback.onError("Failed to parse response: " + e.getMessage());
                        }
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Failed to create request", e);
            if (callback != null) {
                callback.onError("Failed to create request: " + e.getMessage());
            }
        }
    }
    
    private List<UxOut> parseUxOutsDirectArray(String responseBody) {
        List<UxOut> uxouts = new ArrayList<>();
        
        try {
            JSONArray directArray = new JSONArray(responseBody);
            Log.d(TAG, "Parsing direct array format with " + directArray.length() + " items");
            for (int i = 0; i < directArray.length(); i++) {
                JSONObject output = directArray.getJSONObject(i);
                UxOut uxout = UxOut.fromJson(output);
                uxouts.add(uxout);
                Log.d(TAG, "API Service - Added UTXO: " + uxout.hash + " (" + uxout.coins + " coins) for address " + uxout.address);
            }
            Log.d(TAG, "Parsed " + uxouts.size() + " UTXOs from direct array format");
            return uxouts;
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse UTXO response: " + e.getMessage(), e);
        }
        
        return uxouts;
    }

    public void injectTransaction(String rawtx, TransactionCallback callback) {
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("rawtx", rawtx);

            RequestBody body = RequestBody.create(jsonBody.toString(), MediaType.parse("application/json"));

            Request request = new Request.Builder()
                    .url(INJECT_TRANSACTION_URL)
                    .post(body)
                    .build();

            httpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Failed to inject transaction", e);
                    if (callback != null) {
                        callback.onError("Failed to send transaction: " + e.getMessage());
                    }
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String respBody = response.body().string();
                        if (response.isSuccessful()) {
                            Log.d(TAG, "Transaction sent successfully: " + respBody);
                            String txid = extractTxid(respBody);
                            if (callback != null) {
                                callback.onSuccess(txid);
                            }
                        } else {
                            Log.e(TAG, "Transaction failed: " + respBody);
                            if (callback != null) {
                                callback.onError("Transaction failed: " + respBody);
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Failed to parse response", e);
                        if (callback != null) {
                            callback.onError("Failed to parse response: " + e.getMessage());
                        }
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Failed to create request", e);
            if (callback != null) {
                callback.onError("Failed to create request: " + e.getMessage());
            }
        }
    }

    private String extractTxid(String response) {
        try {
            JSONObject json = new JSONObject(response);
            return json.optString("txid", "");
        } catch (Exception e) {
            return "";
        }
    }

    public void injectTransactionSync(String rawtx, TransactionCallback callback) {
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("rawtx", rawtx);

            RequestBody body = RequestBody.create(jsonBody.toString(), MediaType.parse("application/json"));

            Request request = new Request.Builder()
                    .url(INJECT_TRANSACTION_URL)
                    .post(body)
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                String respBody = response.body().string();
                if (response.isSuccessful()) {
                    Log.d(TAG, "Transaction sent successfully: " + respBody);
                    String txid = extractTxid(respBody);
                    if (callback != null) {
                        callback.onSuccess(txid);
                    }
                } else {
                    Log.e(TAG, "Transaction failed: " + respBody);
                    if (callback != null) {
                        callback.onError("Transaction failed: " + respBody);
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to send transaction", e);
            if (callback != null) {
                callback.onError("Failed to send transaction: " + e.getMessage());
            }
        }
    }
}
