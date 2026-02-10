
package com.aixwallet.utils;

import android.os.AsyncTask;
import android.util.Log;

import com.aixwallet.network.AixApiClient;
import com.aixwallet.network.AixService;

import org.json.JSONException;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class BalanceChecker {
    private static final String TAG = "BalanceChecker";
    
    private static final String[] NODE_URLS = {
        "http://104.129.181.173:6789",
        "http://104.129.182.5:6789",
        "http://104.129.183.125:6789"
    };
    
    private static final String BALANCE_ENDPOINT = "/api/balance/";
    
    private static OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    public interface BalanceCallback {
        void onBalanceReceived(double balance);
        void onError(String error);
    }

    public static void checkBalance(String address, BalanceCallback callback) {
        new CheckBalanceTask(callback).execute(address);
    }

    private static class CheckBalanceTask extends AsyncTask<String, Void, String> {
        private final BalanceCallback callback;

        CheckBalanceTask(BalanceCallback callback) {
            this.callback = callback;
        }

        @Override
        protected String doInBackground(String... addresses) {
            if (addresses == null || addresses.length == 0 || addresses[0] == null) {
                return "Address is null or empty";
            }

            String address = addresses[0];
            
            for (String nodeUrl : NODE_URLS) {
                String url = nodeUrl + BALANCE_ENDPOINT + address;
                try {
                    Request request = new Request.Builder()
                            .url(url)
                            .build();
                    
                    Response response = httpClient.newCall(request).execute();
                    if (response.isSuccessful() && response.body() != null) {
                        String result = response.body().string();
                        response.close();
                        return result;
                    }
                    response.close();
                } catch (IOException e) {
                    Log.d(TAG, "Node " + nodeUrl + " failed: " + e.getMessage());
                }
            }
            
            return "All nodes failed";
        }

        @Override
        protected void onPostExecute(String result) {
            if (callback == null) {
                return;
            }

            if (result.startsWith("Error") || result.startsWith("All nodes")) {
                callback.onError(result);
                return;
            }

            try {
                // Try parsing as JSON object with balance field
                org.json.JSONObject json = new org.json.JSONObject(result);
                double balance = json.optDouble("balance", 0.0);
                if (balance > 0) {
                    callback.onBalanceReceived(balance);
                    return;
                }
                
                // Try parsing as direct number
                callback.onBalanceReceived(Double.parseDouble(result.trim()));
            } catch (JSONException e) {
                try {
                    callback.onBalanceReceived(Double.parseDouble(result.trim()));
                } catch (NumberFormatException ex) {
                    Log.e(TAG, "Error parsing balance response: " + result);
                    callback.onError("Error parsing balance response: " + e.getMessage());
                }
            }
        }
    }
}
