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
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_send_aix, container, false);

        initViews(view);
        loadWalletData();

        return view;
    }

    private void initViews(View view) {
        tvSendFrom = view.findViewById(R.id.tv_send_from);
        etSendTo = view.findViewById(R.id.et_send_to);
        etAmount = view.findViewById(R.id.et_amount);
        tvBalance = view.findViewById(R.id.tv_balance);
        tvDebugInfo = view.findViewById(R.id.tv_debug_info);
        btnSendTx = view.findViewById(R.id.btn_send_tx);
        ImageButton btnScanQr = view.findViewById(R.id.btn_scan_qr);

        walletManager = new WalletManager(requireContext());
        transactionSender = new TransactionSender();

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
            Toast.makeText(getContext(), "Please enter recipient address", Toast.LENGTH_SHORT).show();
            return;
        }

        if (amountStr.isEmpty()) {
            Toast.makeText(getContext(), "Please enter amount", Toast.LENGTH_SHORT).show();
            return;
        }

        if (walletManager.getCurrentWallet() == null) {
            Toast.makeText(getContext(), "No wallet loaded", Toast.LENGTH_SHORT).show();
            return;
        }

        BigDecimal amount = new BigDecimal(amountStr);
        if (amount.compareTo(BigDecimal.ZERO) <= 0 || amount.compareTo(availableBalance) > 0) {
            Toast.makeText(getContext(), "Invalid amount", Toast.LENGTH_SHORT).show();
            return;
        }

        isSending = true;
        btnSendTx.setEnabled(false);
        btnSendTx.setText("Sending...");

        transactionSender.sendAix(toAddress, amount.doubleValue(), "", walletManager, new TransactionSender.SendCallback() {
            @Override
            public void onSuccess(String txid) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        isSending = false;
                        btnSendTx.setEnabled(true);
                        btnSendTx.setText("Send");
                        Toast.makeText(getContext(), "Transaction sent!\nTxID: " + txid, Toast.LENGTH_LONG).show();
                        navigateBack();
                    });
                }
            }

            @Override
            public void onError(String error) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        isSending = false;
                        btnSendTx.setEnabled(true);
                        btnSendTx.setText("Send");
                        Toast.makeText(getContext(), "Failed: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            }

            @Override
            public void onErrorDetailed(String error, String debugInfo) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        isSending = false;
                        btnSendTx.setEnabled(true);
                        btnSendTx.setText("Send");
                        // Show detailed error below the button
                        android.util.Log.e("SendAix", "Error: " + error);
                        android.util.Log.e("SendAix", "Debug: " + debugInfo);
                        
                        // Update error text view if exists
                        android.widget.TextView tvError = getView().findViewById(R.id.tv_error);
                        if (tvError != null) {
                            tvError.setText("Error: " + error + "\n\nDebug Info:\n" + debugInfo);
                            tvError.setVisibility(android.view.View.VISIBLE);
                        }
                        
                        Toast.makeText(getContext(), "Failed: " + error + "\n(See details below)", Toast.LENGTH_LONG).show();
                    });
                }
            }

            @Override
            public void onProgress(String status) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> btnSendTx.setText(status));
                }
            }
        });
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
