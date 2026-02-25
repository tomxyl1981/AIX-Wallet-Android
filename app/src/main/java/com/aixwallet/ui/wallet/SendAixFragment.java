package com.aixwallet.ui.wallet;

import android.content.Context;
import android.os.Bundle;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.network.SkycoinApiService;
import com.aixwallet.utils.BalanceChecker;
import com.aixwallet.wallet.TransactionSender;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class SendAixFragment extends Fragment {

    private TextView tvSendFrom;
    private EditText etSendTo;
    private EditText etAmount;
    private TextView tvBalance;
    private TextView tvDebugOutput;
    private Button btnSendTx;
    private Button btnPreview;
    private WalletManager walletManager;
    private Wallet currentWallet;
    private TransactionSender transactionSender;
    private BigDecimal availableBalance = BigDecimal.ZERO;
    private static final String TAG = "SendAixFragment";
    private static final BigDecimal DROPLETS_PER_COIN = new BigDecimal("1000000");
    private boolean isSending = false;
    private static final int REQUEST_QR_SCAN = 1001;

    private static final String BALANCE_API = "http://www.aixexplorer.tech/api/balance?addrs=%s";

    private void debug(String msg) {
        Log.d(TAG, msg);
        if (tvDebugOutput != null && isAdded()) {
            String current = tvDebugOutput.getText().toString();
            String timestamp = java.text.DateFormat.getTimeInstance().format(new java.util.Date());
            tvDebugOutput.setText(current + "\n[" + timestamp + "] " + msg);
            // Scroll to bottom
            tvDebugOutput.post(() -> {
                int scrollAmount = tvDebugOutput.getLayout().getLineTop(tvDebugOutput.getLineCount()) - tvDebugOutput.getHeight();
                if (scrollAmount > 0) {
                    tvDebugOutput.scrollTo(0, scrollAmount);
                } else {
                    tvDebugOutput.scrollTo(0, 0);
                }
            });
        }
    }

    private void debugClear() {
        if (tvDebugOutput != null && isAdded()) {
            tvDebugOutput.setText("");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_send_aix, container, false);
        
        // Initialize views
        tvSendFrom = view.findViewById(R.id.tv_send_from);
        etSendTo = view.findViewById(R.id.et_send_to);
        etAmount = view.findViewById(R.id.et_amount);
        tvBalance = view.findViewById(R.id.tv_balance);
        tvDebugOutput = view.findViewById(R.id.tv_debug_output);
        tvDebugOutput.setOnLongClickListener(v -> {
            copyDebugToClipboard();
            return true;
        });
        btnSendTx = view.findViewById(R.id.btn_send_tx);
        btnPreview = view.findViewById(R.id.btn_preview);
        ImageButton btnScanQr = view.findViewById(R.id.btn_scan_qr);

        walletManager = new WalletManager(requireContext());
        transactionSender = new TransactionSender(walletManager, requireContext());
        transactionSender.setDebugCallback(new TransactionSender.DebugCallback() {
            @Override
            public void onDebug(String message) {
                debug(message);
            }
        });

        btnScanQr.setOnClickListener(v -> showQrScanner());

        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                validateAmount();
            }
        });

        btnPreview.setOnClickListener(v -> previewTransaction());
        btnSendTx.setOnClickListener(v -> sendTransaction());
        
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Load wallet data after views are created
        loadWalletData();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    private void showQrScanner() {
        Intent intent = new Intent(requireContext(), QrScannerActivity.class);
        startActivityForResult(intent, REQUEST_QR_SCAN);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_QR_SCAN && resultCode == android.app.Activity.RESULT_OK) {
            if (data != null && data.hasExtra("address")) {
                String address = data.getStringExtra("address");
                etSendTo.setText(address);
            }
        }
    }

    private void loadWalletData() {
        currentWallet = walletManager.getCurrentWallet();
        if (currentWallet != null) {
            String address = currentWallet.getAddress();
            tvSendFrom.setText(address);
            queryBalance(address);
            // queryOutputs removed - use queryBalance only
        } else {
            tvBalance.setText("Balance: No wallet");
        }
    }

    private void queryBalance(String address) {
        tvBalance.setText("Loading...");
        String url = String.format(BALANCE_API, address);

        BalanceChecker.checkBalance(address, new BalanceChecker.BalanceCallback() {
            @Override
            public void onBalanceReceived(double balance) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Log.d(TAG, "Balance from API: " + balance + " AIX");
                        availableBalance = BigDecimal.valueOf(balance);
                        updateBalanceDisplay();
                    });
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Balance query error: " + error);
            }
        });
    }

    private void queryOutputs(String address) {
        SkycoinApiService apiService = new SkycoinApiService();
        apiService.getUxOuts(address, new SkycoinApiService.UxOutsCallback() {
            @Override
            public void onSuccess(java.util.List<SkycoinApiService.UxOut> uxouts) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Log.d(TAG, "queryOutputs: " + uxouts.size() + " outputs");
                        BigDecimal totalDroplets = BigDecimal.ZERO;
                        for (SkycoinApiService.UxOut ux : uxouts) {
                            Log.d(TAG, "  ux.coins=" + ux.coins);
                            totalDroplets = totalDroplets.add(BigDecimal.valueOf(ux.coins));
                        }

                        BigDecimal totalAix = totalDroplets;
                        Log.d(TAG, "Total from UxOuts: " + totalAix + " AIX");

                        // 只在首次加载时更新
                        if (availableBalance.compareTo(BigDecimal.ZERO) == 0) {
                            availableBalance = totalAix;
                            updateBalanceDisplay();
                        }
                    });
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "queryOutputs error: " + error);
            }
        });
    }

    private void updateBalanceDisplay() {
        BigDecimal displayBalance = availableBalance.divide(DROPLETS_PER_COIN, 2, BigDecimal.ROUND_HALF_UP);
        tvBalance.setText("Available: " + displayBalance.toPlainString() + " AIX");
        tvBalance.setTextColor(0xFF4CAF50);
    }

    private void validateAmount() {
        String amountStr = etAmount.getText().toString().trim();
        if (amountStr.isEmpty()) {
            btnSendTx.setEnabled(false);
            return;
        }

        try {
            BigDecimal amount = new BigDecimal(amountStr);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                btnSendTx.setEnabled(false);
                return;
            }

            // 最多6位小数
            if (amount.scale() > 6) {
                amount = amount.setScale(6, RoundingMode.HALF_UP);
                etAmount.setText(amount.stripTrailingZeros().toPlainString());
                return;
            }

            // Convert amount to droplets for comparison with availableBalance
            BigDecimal amountInDroplets = amount.multiply(DROPLETS_PER_COIN);
            if (amountInDroplets.compareTo(availableBalance) > 0) {
                btnSendTx.setEnabled(false);
                BigDecimal availableAix = availableBalance.divide(DROPLETS_PER_COIN, 2, RoundingMode.HALF_UP);
                tvBalance.setText("Insufficient! Available: " + availableAix.toPlainString() + " AIX");
                tvBalance.setTextColor(0xFFF44336);
            } else {
                btnSendTx.setEnabled(true);
                updateBalanceDisplay();
            }
        } catch (NumberFormatException e) {
            btnSendTx.setEnabled(false);
        }
    }

    private void sendTransaction() {
        if (isSending) return;
        
        debugClear();
        debug("=== START SEND TRANSACTION ===");
        
        String toAddress = etSendTo.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();
        
        if (toAddress.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter recipient address", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (amountStr.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter amount", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            BigDecimal amount = new BigDecimal(amountStr);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                Toast.makeText(requireContext(), "Amount must be positive", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Convert amount to droplets for comparison with availableBalance
            BigDecimal amountInDropletsCheck = amount.multiply(DROPLETS_PER_COIN);
            if (amountInDropletsCheck.compareTo(availableBalance) > 0) {
                Toast.makeText(requireContext(), "Insufficient balance", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Convert AIX to droplets (multiply by 1,000,000)
            long amountInDroplets = amount.multiply(DROPLETS_PER_COIN).longValue();
            String fromAddress = walletManager.getCurrentWallet().getAddress();
            
            debug("FROM: " + fromAddress);
            debug("TO: " + toAddress);
            debug("AMOUNT: " + amountStr + " AIX");
            debug("AMOUNT (droplets): " + amountInDroplets);
            debug("---");
            
            isSending = true;
            btnSendTx.setEnabled(false);
            btnSendTx.setText("Sending...");
            
            debug("Calling transactionSender.sendTransaction...");
            
            transactionSender.sendTransaction(fromAddress, toAddress, amountInDroplets, 
                new TransactionSender.TransactionCallback() {
                    @Override
                    public void onProgress(String message) {
                        requireActivity().runOnUiThread(() -> {
                            debug("PROGRESS: " + message);
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        });
                    }

                    @Override
                    public void onSuccess(String txid) {
                        requireActivity().runOnUiThread(() -> {
                            debug("SUCCESS! TXID: " + txid);
                            debug("=== END SEND TRANSACTION ===");
                            isSending = false;
                            btnSendTx.setEnabled(true);
                            btnSendTx.setText("Send AIX");
                            Toast.makeText(requireContext(), "Transaction sent successfully! TXID: " + txid, 
                                         Toast.LENGTH_LONG).show();
                            // Copy debug info to clipboard
                            copyDebugToClipboard();
                            // Clear inputs
                            etAmount.setText("");
                            etSendTo.setText("");
                        });
                    }

                    @Override
                    public void onError(String error) {
                        requireActivity().runOnUiThread(() -> {
                            debug("ERROR: " + error);
                            debug("=== END SEND TRANSACTION (FAILED) ===");
                            isSending = false;
                            btnSendTx.setEnabled(true);
                            btnSendTx.setText("Send AIX");
                            Toast.makeText(requireContext(), "Transaction failed: " + error, 
                                         Toast.LENGTH_LONG).show();
                            // Copy debug info to clipboard
                            copyDebugToClipboard();
                        });
                    }
                });
                
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Invalid amount format", Toast.LENGTH_SHORT).show();
        }
    }

    private void copyDebugToClipboard() {
        if (tvDebugOutput != null) {
            String debugInfo = tvDebugOutput.getText().toString();
            android.content.ClipboardManager clipboard = (android.content.ClipboardManager) 
                requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            android.content.ClipData clip = android.content.ClipData.newPlainText("Debug Info", debugInfo);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(requireContext(), "Debug info copied to clipboard", Toast.LENGTH_SHORT).show();
        }
    }

    private void navigateBack() {
        WalletListFragment walletListFragment = new WalletListFragment();
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, walletListFragment)
                .commit();
    }

    private void previewTransaction() {
        String toAddress = etSendTo.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();
        
        if (toAddress.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter recipient address", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (amountStr.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter amount", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            BigDecimal amount = new BigDecimal(amountStr);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                Toast.makeText(requireContext(), "Amount must be positive", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (amount.compareTo(availableBalance) > 0) {
                Toast.makeText(requireContext(), "Insufficient balance", Toast.LENGTH_SHORT).show();
                return;
            }
            
            String fromAddress = walletManager.getCurrentWallet().getAddress();
            long amountInDroplets = amount.longValue();
            
            showConfirmDialog(fromAddress, toAddress, amountInDroplets);
            
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Invalid amount format", Toast.LENGTH_SHORT).show();
        }
    }

    private void showConfirmDialog(String fromAddress, String toAddress, long amountInDroplets) {
        StringBuilder dialogContent = new StringBuilder();
        
        dialogContent.append("Transaction Details\n\n");
        dialogContent.append("Date: ").append(java.text.DateFormat.getDateInstance().format(new java.util.Date())).append("\n");
        dialogContent.append("Status: Pending\n\n");
        dialogContent.append("From: ").append(fromAddress).append("\n");
        dialogContent.append("To: ").append(toAddress).append("\n");
        dialogContent.append("Amount: -").append(amountInDroplets).append(" AIX\n\n");
        dialogContent.append("Change Address: ").append(fromAddress).append("\n");
        
        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Confirm Transaction")
            .setMessage(dialogContent.toString())
            .setPositiveButton("Confirm", null)
            .setNegativeButton("Cancel", null)
            .create();
        
        dialog.setOnShowListener(dialogInterface -> {
            Button confirmButton = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE);
            confirmButton.setTextColor(0xFF4CAF50);
            
            Button cancelButton = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE);
            cancelButton.setTextColor(0xFFF44336);
        });
        
        dialog.show();
        
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            btnPreview.setBackgroundColor(0xFF4CAF50);
            btnSendTx.setBackgroundColor(0xFF4CAF50);
            btnSendTx.setEnabled(true);
            Toast.makeText(requireContext(), "Transaction confirmed, ready to send", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
        
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Transaction cancelled", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
    }

    public static SendAixFragment newInstance() {
        return new SendAixFragment();
    }
}
