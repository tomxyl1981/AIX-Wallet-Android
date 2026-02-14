package com.aixwallet.wallet;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;

public class WalletManager {
    private static final String PREFS_NAME = "WalletPrefs";
    private static final String KEY_WALLET = "current_wallet";
    private static final String KEY_HAS_WALLET = "has_wallet";
    private static final String KEY_WALLET_ADDRESSES = "wallet_addresses";

    private SharedPreferences prefs;
    private Wallet currentWallet;
    private List<String> walletAddresses = new ArrayList<>();

    public WalletManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        loadWallet();
        loadWalletAddresses();
    }

    private void loadWalletAddresses() {
        walletAddresses.clear();
        String addressesJson = prefs.getString(KEY_WALLET_ADDRESSES, "");
        if (!addressesJson.isEmpty()) {
            String[] addresses = addressesJson.split(",");
            for (String addr : addresses) {
                if (!addr.trim().isEmpty()) {
                    walletAddresses.add(addr.trim());
                }
            }
        }
    }

    private void saveWalletAddresses() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < walletAddresses.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(walletAddresses.get(i));
        }
        prefs.edit().putString(KEY_WALLET_ADDRESSES, sb.toString()).apply();
    }

    public List<String> getWalletAddresses() {
        return new ArrayList<>(walletAddresses);
    }

    public void addWallet(Wallet wallet) {
        if (walletAddresses.size() >= 1) {
            walletAddresses.clear();
        }
        if (!walletAddresses.contains(wallet.getAddress())) {
            walletAddresses.add(wallet.getAddress());
            saveWalletAddresses();
        }
        setCurrentWallet(wallet);
        setHasWallet(true);
    }

    public boolean hasWallet() {
        if (prefs.getBoolean(KEY_HAS_WALLET, false) && currentWallet == null) {
            loadWallet();
        }
        return prefs.getBoolean(KEY_HAS_WALLET, false);
    }

    public void setHasWallet(boolean hasWallet) {
        prefs.edit().putBoolean(KEY_HAS_WALLET, hasWallet).apply();
    }

    public Wallet getCurrentWallet() {
        if (currentWallet == null && hasWallet()) {
            loadWallet();
        }
        return currentWallet;
    }

    public void setCurrentWallet(Wallet wallet) {
        this.currentWallet = wallet;
        String walletJson = walletToJson(wallet);
        prefs.edit().putString(KEY_WALLET, walletJson).apply();
        wallet.setLastAccessedNow();
    }

    public void saveWallet(Wallet wallet) {
        this.currentWallet = wallet;
        String walletJson = walletToJson(wallet);
        prefs.edit().putString(KEY_WALLET, walletJson).apply();
    }

    public void clearWallets() {
        walletAddresses.clear();
        currentWallet = null;
        prefs.edit()
                .remove(KEY_WALLET)
                .remove(KEY_HAS_WALLET)
                .remove(KEY_WALLET_ADDRESSES)
                .apply();
    }

    public Wallet createWallet(String password) {
        // 清除旧钱包（确保私钥格式正确，未加密）
        clearWallets();
        
        String mnemonic = com.aixwallet.crypto.skycoin.SkycoinWallet.generateMnemonic();
        Wallet wallet = Wallet.createFromMnemonic(mnemonic, password);
        addWallet(wallet);
        return wallet;
    }

    private void loadWallet() {
        String walletJson = prefs.getString(KEY_WALLET, null);
        if (walletJson != null) {
            currentWallet = jsonToWallet(walletJson);
        }
    }

    private String walletToJson(Wallet wallet) {
        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"address\":\"").append(escapeJson(wallet.getAddress())).append("\",");
        json.append("\"publicKey\":\"").append(escapeJson(wallet.getPublicKey())).append("\",");
        json.append("\"privateKey\":\"").append(escapeJson(wallet.getPrivateKey())).append("\",");
        json.append("\"mnemonic\":\"").append(escapeJson(wallet.getMnemonic())).append("\",");
        json.append("\"balance\":").append(wallet.getBalance()).append(",");
        json.append("\"createdAt\":\"").append(escapeJson(wallet.getCreatedAt())).append("\",");
        json.append("\"lastAccessed\":\"").append(escapeJson(wallet.getLastAccessed())).append("\",");
        json.append("\"transactions\":[");
        for (int i = 0; i < wallet.getTransactions().size(); i++) {
            if (i > 0) json.append(",");
            Transaction tx = wallet.getTransactions().get(i);
            json.append("{");
            json.append("\"txid\":\"").append(escapeJson(tx.getTxid())).append("\",");
            json.append("\"from\":\"").append(escapeJson(tx.getFrom())).append("\",");
            json.append("\"to\":\"").append(escapeJson(tx.getTo())).append("\",");
            json.append("\"amount\":").append(tx.getAmount()).append(",");
            json.append("\"fee\":").append(tx.getFee()).append(",");
            json.append("\"confirmations\":").append(tx.getConfirmations()).append(",");
            json.append("\"timestamp\":").append(tx.getTimestamp()).append(",");
            json.append("\"status\":\"").append(escapeJson(tx.getStatus())).append("\"");
            json.append("}");
        }
        json.append("]}");
        return json.toString();
    }

    private Wallet jsonToWallet(String json) {
        Wallet wallet = new Wallet();
        String address = extractValue(json, "address");
        String publicKey = extractValue(json, "publicKey");
        String privateKey = extractValue(json, "privateKey");
        String mnemonic = extractValue(json, "mnemonic");
        String createdAt = extractValue(json, "createdAt");
        String lastAccessed = extractValue(json, "lastAccessed");

        wallet.setAddress(address);
        wallet.setPublicKey(publicKey);
        wallet.setPrivateKey(privateKey);
        wallet.setMnemonic(mnemonic);
        wallet.setCreatedAt(createdAt);
        wallet.setLastAccessed(lastAccessed);
        
        // Safely parse balance, default to 0 if null or invalid
        String balanceStr = extractValue(json, "balance");
        double balance = 0.0;
        if (balanceStr != null && !balanceStr.isEmpty()) {
            try {
                balance = Double.parseDouble(balanceStr);
            } catch (NumberFormatException e) {
                // Log error and use default value
                android.util.Log.e("WalletManager", "Error parsing balance: " + e.getMessage());
            }
        }
        wallet.setBalance(balance);

        String transactionsJson = extractArray(json, "transactions");
        if (transactionsJson != null) {
            String[] txStrings = transactionsJson.split("\\}\\s*,\\s*\\{");
            for (String txStr : txStrings) {
                txStr = "{" + txStr + "}";
                String txid = extractValue(txStr, "txid");
                String from = extractValue(txStr, "from");
                String to = extractValue(txStr, "to");
                
                // Safely parse amount
                String amountStr = extractValue(txStr, "amount");
                double amount = 0.0;
                if (amountStr != null && !amountStr.isEmpty()) {
                    try {
                        amount = Double.parseDouble(amountStr);
                    } catch (NumberFormatException e) {
                        android.util.Log.e("WalletManager", "Error parsing amount: " + e.getMessage());
                    }
                }
                
                // Safely parse fee
                String feeStr = extractValue(txStr, "fee");
                double fee = 0.0;
                if (feeStr != null && !feeStr.isEmpty()) {
                    try {
                        fee = Double.parseDouble(feeStr);
                    } catch (NumberFormatException e) {
                        android.util.Log.e("WalletManager", "Error parsing fee: " + e.getMessage());
                    }
                }
                
                // Safely parse confirmations
                String confirmationsStr = extractValue(txStr, "confirmations");
                int confirmations = 0;
                if (confirmationsStr != null && !confirmationsStr.isEmpty()) {
                    try {
                        confirmations = Integer.parseInt(confirmationsStr);
                    } catch (NumberFormatException e) {
                        android.util.Log.e("WalletManager", "Error parsing confirmations: " + e.getMessage());
                    }
                }
                
                // Safely parse timestamp
                String timestampStr = extractValue(txStr, "timestamp");
                long timestamp = 0;
                if (timestampStr != null && !timestampStr.isEmpty()) {
                    try {
                        timestamp = Long.parseLong(timestampStr);
                    } catch (NumberFormatException e) {
                        android.util.Log.e("WalletManager", "Error parsing timestamp: " + e.getMessage());
                    }
                }
                
                String status = extractValue(txStr, "status");

                Transaction tx = new Transaction(txid, from, to, amount, fee, confirmations, timestamp, status);
                wallet.addTransaction(tx);
            }
        }

        return wallet;
    }

    private String extractValue(String json, String key) {
        String pattern = "\"" + key + "\":\"([^\"]+)\"";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    private String extractArray(String json, String key) {
        String pattern = "\"" + key + "\":\\[([\\s\\S]*)\\]";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    public void clear() {
        prefs.edit().clear().apply();
        currentWallet = null;
    }
}