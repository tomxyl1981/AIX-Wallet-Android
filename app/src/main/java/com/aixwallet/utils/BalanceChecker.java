
package com.aixwallet.utils;

import android.os.AsyncTask;
import android.util.Log;

import org.json.JSONException;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class BalanceChecker {
    private static final String TAG = "BalanceChecker";
    
    private static final String BALANCE_API_URL = "http://www.aixexplorer.tech/api/balance?addrs=%s";
    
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
            String url = String.format(BALANCE_API_URL, address);
            
            try {
                Request request = new Request.Builder()
                        .url(url)
                        .build();
                
                Response response = httpClient.newCall(request).execute();
                if (response.isSuccessful() && response.body() != null) {
                    String result = response.body().string();
                    response.close();
                    Log.d(TAG, "Balance response: " + result);
                    return result;
                }
                response.close();
            } catch (IOException e) {
                Log.e(TAG, "Error fetching balance", e);
                return "Error: " + e.getMessage();
            }
            
            return "Error: Failed to fetch balance";
        }

        @Override
        protected void onPostExecute(String result) {
            if (callback == null) {
                return;
            }

            if (result.startsWith("Error")) {
                callback.onError(result);
                return;
            }

            try {
                org.json.JSONObject json = new org.json.JSONObject(result);
                org.json.JSONObject confirmed = json.optJSONObject("confirmed");
                if (confirmed != null) {
                    long coinsDroplets = confirmed.optLong("coins", 0);
                    Log.d(TAG, "API raw coins (droplets): " + coinsDroplets);
                    double balance = coinsDroplets / 1000000.0;
                    Log.d(TAG, "Calculated balance (AIX): " + balance);
                    callback.onBalanceReceived(balance);
                } else {
                    Log.e(TAG, "No 'confirmed' field, checking addresses");
                    org.json.JSONObject addresses = json.optJSONObject("addresses");
                    if (addresses != null) {
                        String addr = addresses.keys().next();
                        org.json.JSONObject addrData = addresses.optJSONObject(addr);
                        if (addrData != null) {
                            org.json.JSONObject addrConfirmed = addrData.optJSONObject("confirmed");
                            if (addrConfirmed != null) {
                                long coins = addrConfirmed.optLong("coins", 0);
                                double balance = coins / 1000000.0;
                                callback.onBalanceReceived(balance);
                                return;
                            }
                        }
                    }
                    callback.onError("Invalid response format");
                }
            } catch (JSONException e) {
                Log.e(TAG, "Error parsing balance response: " + result);
                callback.onError("Error parsing balance response");
            }
        }
    }
}
