package com.aixwallet.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.aixwallet.model.ServerStats;
import org.json.JSONObject;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class NetworkTestUtil {
    private static final String TAG = "NetworkTestUtil";
    private static final String SERVER_STATS_URL = "http://104.129.182.5:6789/getSupportedCoins";
    
    private static OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();
    
    public interface NetworkTestCallback {
        void onSuccess(ServerStats stats);
        void onError(String error);
    }
    
    /**
     * 测试网络连接并获取服务器状态
     */
    public static void testNetworkConnection(NetworkTestCallback callback) {
        Log.d(TAG, "Starting network test to: " + SERVER_STATS_URL);
        
        Request request = new Request.Builder()
                .url(SERVER_STATS_URL)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Network request failed: " + e.getMessage(), e);
                postToMainThread(() -> callback.onError("Network connection failed: " + e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                Log.d(TAG, "Network response received, code: " + response.code());
                
                if (response.isSuccessful()) {
                    String responseData = response.body().string();
                    Log.d(TAG, "Response body: " + responseData);
                    
                    try {
                        JSONObject json = new JSONObject(responseData);

                        // Extract AIX information
                        JSONObject aixCoin = json.optJSONObject("AIX");

                        String aixStatus = "AIX Not Available";
                        String networkStatus = "Unknown";
                        String blockHeight = "N/A";
                        String totalSupply = "N/A";

                        if (aixCoin != null) {
                            String coinName = aixCoin.optString("nameInEnglish", "AIX");
                            aixStatus = coinName + " Supported";

                            // Extract network status if available
                            networkStatus = aixCoin.optString("networkStatus", "Operational");

                            // Extract block height if available
                            Object blockHeightObj = aixCoin.opt("blockHeight");
                            if (blockHeightObj != null) {
                                if (blockHeightObj instanceof Integer) {
                                    blockHeight = String.valueOf(blockHeightObj);
                                } else if (blockHeightObj instanceof String) {
                                    blockHeight = (String) blockHeightObj;
                                } else {
                                    blockHeight = blockHeightObj.toString();
                                }
                            }

                            // Extract total supply if available
                            Object totalSupplyObj = aixCoin.opt("totalSupply");
                            if (totalSupplyObj != null) {
                                if (totalSupplyObj instanceof Number) {
                                    double supplyValue = ((Number) totalSupplyObj).doubleValue();
                                    totalSupply = String.format("%.2f", supplyValue);
                                } else if (totalSupplyObj instanceof String) {
                                    totalSupply = (String) totalSupplyObj;
                                } else {
                                    totalSupply = totalSupplyObj.toString();
                                }
                            }
                        }

                        ServerStats stats = new ServerStats(
                            aixStatus,
                            networkStatus,
                            blockHeight,
                            totalSupply
                        );
                        
                        Log.d(TAG, "Parsed server stats: " + stats.getAixStatus() + ", " + 
                              stats.getNetworkStatus() + ", " + stats.getBlockHeight() + ", " + 
                              stats.getTotalSupply());
                        
                        postToMainThread(() -> callback.onSuccess(stats));
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing response: " + e.getMessage(), e);
                        postToMainThread(() -> callback.onError("Error parsing server stats response: " + e.getMessage()));
                    }
                } else {
                    Log.e(TAG, "Server returned error code: " + response.code());
                    postToMainThread(() -> callback.onError("Server error: " + response.code()));
                }
                response.close();
            }
        });
    }
    
    private static void postToMainThread(Runnable runnable) {
        new Handler(Looper.getMainLooper()).post(runnable);
    }
}