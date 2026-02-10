package com.aixwallet.wallet;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Date;

public class Transaction {
    private String txid;
    private String hash;
    private String from;
    private String to;
    private double amount;
    private double fee;
    private int confirmations;
    private long timestamp;
    private String status;

    public Transaction() {
    }

    public Transaction(String txid, String from, String to, double amount, double fee, int confirmations, long timestamp, String status) {
        this.txid = txid;
        this.from = from;
        this.to = to;
        this.amount = amount;
        this.fee = fee;
        this.confirmations = confirmations;
        this.timestamp = timestamp;
        this.status = status;
    }

    public String getTxid() {
        return txid;
    }

    public String getHash() {
        return hash;
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public double getAmount() {
        return amount;
    }

    public double getFee() {
        return fee;
    }

    public int getConfirmations() {
        return confirmations;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public Date getDate() {
        return new Date(timestamp);
    }

    public String getStatus() {
        return status;
    }

    public boolean isConfirmed() {
        return "confirmed".equals(status);
    }

    public boolean isPending() {
        return "pending".equals(status);
    }

    public boolean isFailed() {
        return "failed".equals(status);
    }

    public static Transaction fromJson(String json) throws JSONException {
        JSONObject jsonObject = new JSONObject(json);
        Transaction transaction = new Transaction();
        
        transaction.txid = jsonObject.optString("txid", "");
        transaction.hash = jsonObject.optString("hash", "");
        transaction.from = jsonObject.optString("from", "");
        transaction.to = jsonObject.optString("to", "");
        transaction.amount = jsonObject.optDouble("amount", 0.0);
        transaction.fee = jsonObject.optDouble("fee", 0.0);
        transaction.confirmations = jsonObject.optInt("confirmations", 0);
        transaction.timestamp = jsonObject.optLong("timestamp", 0L);
        transaction.status = jsonObject.optString("status", "pending");
        
        return transaction;
    }

    public String toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("txid", txid);
        jsonObject.put("hash", hash);
        jsonObject.put("from", from);
        jsonObject.put("to", to);
        jsonObject.put("amount", amount);
        jsonObject.put("fee", fee);
        jsonObject.put("confirmations", confirmations);
        jsonObject.put("timestamp", timestamp);
        jsonObject.put("status", status);
        return jsonObject.toString();
    }
}
