package com.aixwallet.ui.wallet;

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
    private TextView tvDebugInfo;
    private Button btnSendTx;
    private WalletManager walletManager;
    private Wallet currentWallet;
    private TransactionSender transactionSender;
    private BigDecimal availableBalance = BigDecimal.ZERO;
    private static final String TAG = "SendAixFragment";
    private static final BigDecimal DROPLETS_PER_COIN = new BigDecimal("1000000");
    private boolean isSending = false;
    private static final int REQUEST_QR_SCAN = 1001;

    private static final String BALANCE_API = "http://www.aixexplorer.tech/api/balance?addrs=%s";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_send_aix, container, false);
        
        // Initialize views
        tvSendFrom = view.findViewById(R.id.tv_send_from);
        etSendTo = view.findViewById(R.id.et_send_to);
        etAmount = view.findViewById(R.id.et_amount);
        tvBalance = view.findViewById(R.id.tv_balance);
        tvDebugInfo = view.findViewById(R.id.tv_debug_info);
        btnSendTx = view.findViewById(R.id.btn_send_tx);
        ImageButton btnScanQr = view.findViewById(R.id.btn_scan_qr);

        walletManager = new WalletManager(requireContext());
        transactionSender = new TransactionSender(walletManager, requireContext());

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
            queryOutputs(address);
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

                        BigDecimal totalAix = totalDroplets.divide(DROPLETS_PER_COIN, 6, RoundingMode.HALF_UP);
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
        tvBalance.setText("Available: " + availableBalance.stripTrailingZeros().toPlainString() + " AIX");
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

            if (amount.compareTo(availableBalance) > 0) {
                btnSendTx.setEnabled(false);
                tvBalance.setText("Insufficient! Available: " + availableBalance.stripTrailingZeros().toPlainString() + " AIX");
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
            
            // Convert to droplets (smallest unit)
            long amountInDroplets = amount.multiply(DROPLETS_PER_COIN).longValue();
            String fromAddress = walletManager.getCurrentWallet().getAddress();
            
            isSending = true;
            btnSendTx.setEnabled(false);
            btnSendTx.setText("Sending...");
            
            transactionSender.sendTransaction(fromAddress, toAddress, amountInDroplets, 
                new TransactionSender.TransactionCallback() {
                    @Override
                    public void onProgress(String message) {
                        requireActivity().runOnUiThread(() -> {
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        });
                    }

                    @Override
                    public void onSuccess(String txid) {
                        requireActivity().runOnUiThread(() -> {
                            isSending = false;
                            btnSendTx.setEnabled(true);
                            btnSendTx.setText("Send AIX");
                            Toast.makeText(requireContext(), "Transaction sent successfully! TXID: " + txid, 
                                         Toast.LENGTH_LONG).show();
                            // Clear inputs
                            etAmount.setText("");
                            etSendTo.setText("");
                        });
                    }

                    @Override
                    public void onError(String error) {
                        requireActivity().runOnUiThread(() -> {
                            isSending = false;
                            btnSendTx.setEnabled(true);
                            btnSendTx.setText("Send AIX");
                            Toast.makeText(requireContext(), "Transaction failed: " + error, 
                                         Toast.LENGTH_LONG).show();
                        });
                    }
                });
                
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Invalid amount format", Toast.LENGTH_SHORT).show();
        }
    }

    private void navigateBack() {
        WalletListFragment walletListFragment = new WalletListFragment();
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, walletListFragment)
                .commit();
    }

    public static SendAixFragment newInstance() {
        return new SendAixFragment();
    }
}
