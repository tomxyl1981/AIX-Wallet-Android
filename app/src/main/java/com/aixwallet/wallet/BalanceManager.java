package com.aixwallet.wallet;

import android.content.Context;
import android.content.SharedPreferences;

public class BalanceManager {
    private static final String PREFS_NAME = "BalancePrefs";
    private static final String KEY_BALANCE = "balance";
    private static final String KEY_LAST_UPDATED = "last_updated";

    private SharedPreferences prefs;
    private double currentBalance;

    public BalanceManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.currentBalance = prefs.getFloat(KEY_BALANCE, 0f);
    }

    public void updateBalance(double balance) {
        this.currentBalance = balance;
        prefs.edit().putFloat(KEY_BALANCE, (float) balance).apply();
        prefs.edit().putLong(KEY_LAST_UPDATED, System.currentTimeMillis()).apply();
    }

    public double getCurrentBalance() {
        return currentBalance;
    }

    public long getLastUpdated() {
        return prefs.getLong(KEY_LAST_UPDATED, 0);
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
