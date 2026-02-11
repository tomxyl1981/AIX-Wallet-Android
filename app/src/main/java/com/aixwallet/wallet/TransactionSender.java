package com.aixwallet.wallet;

import android.util.Log;

import com.aixwallet.crypto.skycoin.SkycoinTransaction;
import com.aixwallet.network.SkycoinApiService;
import com.aixwallet.network.SkycoinApiService.UxOut;

import java.util.List;

public class TransactionSender {

    private static final String TAG = "TransactionSender";

    private SkycoinApiService apiService;
    private WalletManager walletManager;

    public interface SendCallback {
        void onSuccess(String txid);
        void onError(String error);
        void onProgress(String status);
    }

    public TransactionSender(WalletManager walletManager) {
        this.walletManager = walletManager;
        this.apiService = new SkycoinApiService();
    }

    public void sendAix(String toAddress, double amount, String password, SendCallback callback) {
        Log.d(TAG, "Starting send: " + amount + " AIX to " + toAddress);

        Wallet wallet = walletManager.getCurrentWallet();
        if (wallet == null) {
            callback.onError("No wallet loaded");
            return;
        }

        String privateKey = wallet.getPrivateKeyRevealed(password);
        String fromAddress = wallet.getAddress();

        if (privateKey.startsWith("Error:")) {
            callback.onError("Failed to decrypt wallet: " + privateKey);
            return;
        }

        // Validate private key format (should be 64 hex characters)
        if (privateKey == null || privateKey.length() != 64) {
            callback.onError("Invalid private key format. Length: " + (privateKey != null ? privateKey.length() : 0));
            return;
        }

        long amountInDroplets = (long) (amount * 1000000);

        callback.onProgress("Fetching unspent outputs...");

        apiService.getUxOuts(fromAddress, new SkycoinApiService.UxOutsCallback() {
            @Override
            public void onSuccess(List<UxOut> uxouts) {
                if (uxouts.isEmpty()) {
                    callback.onError("No unspent outputs found");
                    return;
                }

                callback.onProgress("Building transaction...");

                try {
                    long totalCoins = 0;
                    List<String> inputHashes = new java.util.ArrayList<>();
                    List<SkycoinTransaction.UxBody> uxBodies = new java.util.ArrayList<>();

                    for (UxOut ux : uxouts) {
                        totalCoins += ux.coins;
                        inputHashes.add(ux.getApiHash());
                        uxBodies.add(new SkycoinTransaction.UxBody(
                                ux.srcTransaction,
                                ux.address,
                                ux.coins,
                                ux.hours
                        ));
                    }

                    if (totalCoins < amountInDroplets) {
                        callback.onError("Insufficient balance. Have: " + (totalCoins / 1000000.0) + " AIX, Need: " + amount + " AIX");
                        return;
                    }

                    long changeCoins = totalCoins - amountInDroplets;
                    long changeHours = calculateChangeHours(uxBodies);

                    SkycoinTransaction.Transaction tx = SkycoinTransaction.createTransaction(
                            inputHashes,
                            uxBodies,
                            toAddress,
                            amountInDroplets,
                            fromAddress,
                            changeHours,
                            privateKey
                    );

                    byte[] serialized = tx.serialize();
                    String rawtx = SkycoinTransaction.bytesToHex(serialized);

                    Log.d(TAG, "=== Transaction Debug ===");
                    Log.d(TAG, "Raw tx hex length: " + rawtx.length());
                    Log.d(TAG, "Inputs: " + tx.inputs.size());
                    for (int i = 0; i < tx.inputs.size(); i++) {
                        Log.d(TAG, "  Input[" + i + "]: " + tx.inputs.get(i));
                    }
                    Log.d(TAG, "Outputs: " + tx.outputs.size());
                    for (int i = 0; i < tx.outputs.size(); i++) {
                        SkycoinTransaction.TransactionOutput out = tx.outputs.get(i);
                        Log.d(TAG, "  Output[" + i + "]: addr=" + out.address + ", coins=" + out.coins + ", hours=" + out.hours);
                    }
                    Log.d(TAG, "InnerHash: " + tx.innerHash);
                    Log.d(TAG, "Sigs: " + tx.sigs.size());

                    callback.onProgress("Broadcasting transaction...");

                    apiService.injectTransaction(rawtx, new SkycoinApiService.TransactionCallback() {
                        @Override
                        public void onSuccess(String txid) {
                            Log.d(TAG, "Transaction sent successfully: " + txid);
                            callback.onSuccess(txid);
                        }

                        @Override
                        public void onError(String error) {
                            Log.e(TAG, "Transaction failed: " + error);
                            callback.onError(error);
                        }
                    });

                } catch (Exception e) {
                    Log.e(TAG, "Failed to create transaction", e);
                    callback.onError("Failed to create transaction: " + e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Failed to get uxouts: " + error);
                callback.onError("Failed to get unspent outputs: " + error);
            }
        });
    }

    private long calculateChangeHours(List<SkycoinTransaction.UxBody> uxBodies) {
        long totalHours = 0;
        for (SkycoinTransaction.UxBody ux : uxBodies) {
            totalHours += ux.hours;
        }
        return totalHours;
    }
}
