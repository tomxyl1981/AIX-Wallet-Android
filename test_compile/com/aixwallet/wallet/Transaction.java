package com.aixwallet.wallet;

import java.util.Date;

// Simplified Transaction class without Android dependencies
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
}