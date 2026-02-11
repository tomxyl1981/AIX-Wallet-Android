package com.aixwallet.network;

import android.util.Log;

import com.aixwallet.crypto.skycoin.SkycoinTransaction;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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

public class SkycoinApiService {

    private static final String TAG = "SkycoinApiService";

    private static final String INJECT_TRANSACTION_URL = "http://104.129.182.5:6789/AIX/injectTransaction";

    private static final MediaType FORM_CONTENT_TYPE =
            MediaType.parse("application/x-www-form-urlencoded");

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
            ux.hash = json.optString("hash", "");
            ux.address = json.optString("owner_address", json.optString("address", ""));
            ux.coins = parseCoins(json.optString("coins", "0"));
            ux.hours = json.optLong("calculated_hours", json.optLong("hours", 0));
            ux.srcTransaction = json.optString("src_tx", json.optString("src_transaction", ""));
            return ux;
        }

        private static long parseCoins(String coinsStr) {
            try {
                return (long) (Double.parseDouble(coinsStr) * 1000000);
            } catch (Exception e) {
                return 0;
            }
        }

        public byte[] hashBytes() {
            byte[] addrBytes = SkycoinTransaction.decodeBase58Address(address);
            if (addrBytes.length != 25) {
                Log.w(TAG, "Address bytes length: " + addrBytes.length + ", expected 25");
            }
            byte[] srcTxBytes = SkycoinTransaction.hexToBytes(srcTransaction);
            byte[] coinsBytes = SkycoinTransaction.longToBytesLE(coins);
            byte[] hoursBytes = SkycoinTransaction.longToBytesLE(hours);

            byte[] bodyBytes = new byte[32 + 25 + 8 + 8];
            int pos = 0;
            System.arraycopy(srcTxBytes, 0, bodyBytes, pos, 32);
            pos += 32;
            System.arraycopy(addrBytes, 0, bodyBytes, pos, Math.min(25, addrBytes.length));
            pos += 25;
            System.arraycopy(coinsBytes, 0, bodyBytes, pos, 8);
            pos += 8;
            System.arraycopy(hoursBytes, 0, bodyBytes, pos, 8);

            byte[] calculatedHash = SkycoinTransaction.sha256(SkycoinTransaction.sha256(bodyBytes));
            String calculatedHex = SkycoinTransaction.bytesToHex(calculatedHash);

            Log.d(TAG, "UxOut hash comparison:");
            Log.d(TAG, "  API returned hash: " + hash);
            Log.d(TAG, "  Calculated hash:  " + calculatedHex);
            Log.d(TAG, "  Match: " + hash.equalsIgnoreCase(calculatedHex));

            return calculatedHash;
        }

        public String getApiHash() {
            return hash;
        }

        public String hashHex() {
            return SkycoinTransaction.bytesToHex(hashBytes());
        }
    }

    public void getUxOuts(String address, UxOutsCallback callback) {
        String url = "http://104.129.182.5:6789/AIX/getOutputs?addrs=" + address;

        Request request = new Request.Builder()
                .url(url)
                .get()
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
                    String body = response.body().string();
                    if (response.isSuccessful()) {
                        List<UxOut> uxouts = parseUxOuts(body);
                        if (callback != null) {
                            callback.onSuccess(uxouts);
                        }
                    } else {
                        Log.e(TAG, "API error: " + body);
                        if (callback != null) {
                            callback.onError("API error: " + body);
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
    }

    private List<UxOut> parseUxOuts(String responseBody) {
        List<UxOut> uxouts = new ArrayList<>();
        try {
            // 尝试解析为 JSON 数组（有些节点直接返回数组）
            JSONArray array = new JSONArray(responseBody);
            for (int i = 0; i < array.length(); i++) {
                JSONObject output = array.getJSONObject(i);
                uxouts.add(UxOut.fromJson(output));
            }
        } catch (Exception e1) {
            try {
                // 尝试解析为包含 head_outputs 的对象
                JSONObject json = new JSONObject(responseBody);
                JSONArray headOutputs = json.optJSONArray("head_outputs");
                if (headOutputs != null) {
                    for (int i = 0; i < headOutputs.length(); i++) {
                        JSONObject output = headOutputs.getJSONObject(i);
                        uxouts.add(UxOut.fromJson(output));
                    }
                }
            } catch (Exception e2) {
                Log.e(TAG, "Failed to parse outputs JSON", e2);
            }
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
