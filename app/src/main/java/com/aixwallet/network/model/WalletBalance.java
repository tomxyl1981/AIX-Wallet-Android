package com.aixwallet.network.model;

import org.json.JSONException;
import org.json.JSONObject;

public class WalletBalance {
    public String address;
    public double balance;
    public String currency;
    public double lockedBalance;
    public String lastUpdated;

    public WalletBalance() {
    }

    public WalletBalance(String address, double balance, String currency) {
        this.address = address;
        this.balance = balance;
        this.currency = currency;
    }

    public static WalletBalance fromJson(String json) throws JSONException {
        JSONObject jsonObject = new JSONObject(json);
        WalletBalance walletBalance = new WalletBalance();
        walletBalance.address = jsonObject.optString("address", "");
        walletBalance.balance = jsonObject.optDouble("balance", 0.0);
        walletBalance.currency = jsonObject.optString("currency", "");
        walletBalance.lockedBalance = jsonObject.optDouble("lockedBalance", 0.0);
        walletBalance.lastUpdated = jsonObject.optString("lastUpdated", "");
        return walletBalance;
    }

    public String toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("address", address);
        jsonObject.put("balance", balance);
        jsonObject.put("currency", currency);
        jsonObject.put("lockedBalance", lockedBalance);
        jsonObject.put("lastUpdated", lastUpdated);
        return jsonObject.toString();
    }
}
