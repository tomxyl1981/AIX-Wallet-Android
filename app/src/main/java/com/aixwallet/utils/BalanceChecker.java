
package com.aixwallet.utils;

import android.os.AsyncTask;
import android.util.Log;

import com.aixwallet.network.AixApiClient;
import com.aixwallet.network.AixService;
import com.aixwallet.network.model.WalletBalance;

import org.json.JSONException;

public class BalanceChecker {
    private static final String TAG = "BalanceChecker";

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
            try {
                AixService apiService = AixApiClient.getApiService();
                return apiService.getBalance(address).execute().body();
            } catch (Exception e) {
                Log.e(TAG, "Error checking balance", e);
                return "Error: " + e.getMessage();
            }
        }

        @Override
        protected void onPostExecute(String result) {
            super.onPostExecute(result);

            if (callback == null) {
                return;
            }

            if (result.startsWith("Error")) {
                callback.onError(result);
                return;
            }

            try {
                WalletBalance walletBalance = WalletBalance.fromJson(result);
                callback.onBalanceReceived(walletBalance.balance);
            } catch (JSONException e) {
                Log.e(TAG, "Error parsing balance response", e);
                callback.onError("Error parsing balance response: " + e.getMessage());
            }
        }
    }
}
