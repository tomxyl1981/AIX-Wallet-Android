package com.aixwallet.ui.wallet;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.AsyncTask;
import com.aixwallet.widget.ConfirmDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.aixwallet.R;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import com.aixwallet.utils.BalanceChecker;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WalletListFragment extends Fragment {

    private TextView tvNoWallet;
    private CardView cardSingleWallet;
    private TextView tvWalletAddress;
    private Button btnCopyAddress;
    private CardView cardWalletDetail;
    private TextView tvWalletAddressDetail, tvBalance, tvStatus, tvCreatedAt;
    private TextView tvTransactionsHeader;
    private LinearLayout layoutTransactions;
    private LinearLayout layoutSendReceive;
    private Button btnSend;
    private Button btnReceive;
    private WalletManager walletManager;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    private String currentAddress;
    private OkHttpClient httpClient = new OkHttpClient();

    private static final String TRANSACTIONS_API_URL = "http://www.aixexplorer.tech/api/address?address=%s";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_wallet_list, container, false);

        initViews(view);
        loadWallets();

        return view;
    }

    private void initViews(View view) {
        tvNoWallet = view.findViewById(R.id.tv_no_wallet);
        cardSingleWallet = view.findViewById(R.id.card_single_wallet);
        tvWalletAddress = view.findViewById(R.id.tv_wallet_address);
        btnCopyAddress = view.findViewById(R.id.btn_copy_address);
        cardWalletDetail = view.findViewById(R.id.card_wallet_detail);
        tvWalletAddressDetail = view.findViewById(R.id.tv_wallet_address_detail);
        tvBalance = view.findViewById(R.id.tv_balance);
        tvStatus = view.findViewById(R.id.tv_status);
        tvCreatedAt = view.findViewById(R.id.tv_created_at);
        tvTransactionsHeader = view.findViewById(R.id.tv_transactions_header);
        layoutTransactions = view.findViewById(R.id.layout_transactions);
        layoutSendReceive = view.findViewById(R.id.layout_send_receive);
        btnSend = view.findViewById(R.id.btn_send);
        btnReceive = view.findViewById(R.id.btn_receive);
        walletManager = new WalletManager(requireContext());

        btnSend.setOnClickListener(v -> navigateToSend());
        btnReceive.setOnClickListener(v -> navigateToReceive());
    }

    private void loadWallets() {
        java.util.List<String> addresses = walletManager.getWalletAddresses();
        
        if (addresses.isEmpty()) {
            tvNoWallet.setVisibility(View.VISIBLE);
            cardSingleWallet.setVisibility(View.GONE);
            layoutSendReceive.setVisibility(View.GONE);
            hideWalletDetail();
        } else {
            String address = addresses.get(0);
            tvNoWallet.setVisibility(View.GONE);
            cardSingleWallet.setVisibility(View.VISIBLE);
            layoutSendReceive.setVisibility(View.VISIBLE);
            tvWalletAddress.setText(address);
            
            // 点击复制按钮复制地址
            btnCopyAddress.setOnClickListener(v -> {
                copyToClipboard(address);
            });
            
            cardSingleWallet.setOnClickListener(v -> showWalletDetail(address));
            cardSingleWallet.setOnLongClickListener(v -> {
                showDeleteConfirmationDialog(address);
                return true;
            });
        }
    }

    private void showDeleteConfirmationDialog(String address) {
        new ConfirmDialog(requireContext())
                .setTitle("Delete Wallet")
                .setMessage("Are you sure you want to delete this wallet?\n\n" + address)
                .setConfirmText("Delete")
                .setCancelText("Cancel")
                .setConfirmListener(this::deleteWallet)
                .setCancelListener(() -> {})
                .showDialog();
    }

    private void deleteWallet() {
        walletManager.clearWallets();
        hideWalletDetail();
        loadWallets();
    }

    private void hideWalletDetail() {
        cardWalletDetail.setVisibility(View.GONE);
        tvTransactionsHeader.setVisibility(View.GONE);
        layoutTransactions.setVisibility(View.GONE);
        layoutTransactions.removeAllViews();
    }

    private void showWalletDetail(String address) {
        Wallet wallet = walletManager.getCurrentWallet();
        currentAddress = address;
        
        hideWalletDetail();
        
        if (wallet != null && wallet.getAddress().equals(address)) {
            cardWalletDetail.setVisibility(View.VISIBLE);
            tvWalletAddressDetail.setText(wallet.getAddress());
            tvBalance.setText("Loading...");
            tvStatus.setText("Loading...");
            tvStatus.setTextColor(getResources().getColor(R.color.secondary_text, null));
            
            if (wallet.getCreatedAt() != null) {
                try {
                    long timestamp = Long.parseLong(wallet.getCreatedAt());
                    String formattedDate = dateFormat.format(new Date(timestamp));
                    tvCreatedAt.setText(formattedDate);
                } catch (NumberFormatException e) {
                    tvCreatedAt.setText("-");
                }
            } else {
                tvCreatedAt.setText("-");
            }

            BalanceChecker.checkBalance(address, new BalanceChecker.BalanceCallback() {
                @Override
                public void onBalanceReceived(double balance) {
                    if (getActivity() != null && currentAddress.equals(address)) {
                        getActivity().runOnUiThread(() -> {
                            double displayBalance = balance / 1000000.0;
                            tvBalance.setText(String.format("%.2f AIX", displayBalance));
                            tvStatus.setText("Active");
                            tvStatus.setTextColor(getResources().getColor(R.color.success, null));
                        });
                    }
                }

                @Override
                public void onError(String error) {
                    if (getActivity() != null && currentAddress.equals(address)) {
                        getActivity().runOnUiThread(() -> {
                            tvBalance.setText("Error");
                            tvStatus.setText("Offline");
                            tvStatus.setTextColor(getResources().getColor(R.color.error, null));
                        });
                    }
                }
            });

            loadTransactions(address);
        }
    }

    private void loadTransactions(String address) {
        new LoadTransactionsTask().execute(address);
    }

    private class LoadTransactionsTask extends AsyncTask<String, Void, String> {
        @Override
        protected String doInBackground(String... addresses) {
            String addr = addresses[0];
            String url = String.format(TRANSACTIONS_API_URL, addr);
            
            try {
                Request request = new Request.Builder()
                        .url(url)
                        .build();
                
                Response response = httpClient.newCall(request).execute();
                if (response.isSuccessful() && response.body() != null) {
                    return response.body().string();
                }
            } catch (IOException e) {
                return "Error: " + e.getMessage();
            }
            return "Error: Failed to fetch transactions";
        }

        @Override
        protected void onPostExecute(String result) {
            if (getActivity() == null || currentAddress == null) return;
            
            if (result.startsWith("Error")) {
                return;
            }
            
            try {
                JSONArray transactions = new JSONArray(result);
                if (transactions.length() > 0) {
                    layoutTransactions.removeAllViews();
                    
                    for (int i = 0; i < transactions.length(); i++) {
                        JSONObject tx = transactions.getJSONObject(i);
                        addTransactionView(tx);
                    }
                    
                    tvTransactionsHeader.setVisibility(View.VISIBLE);
                    layoutTransactions.setVisibility(View.VISIBLE);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void addTransactionView(JSONObject tx) {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        View txView = inflater.inflate(R.layout.item_transaction, layoutTransactions, false);
        
        try {
            TextView tvTxid = txView.findViewById(R.id.tx_id);
            TextView tvAmount = txView.findViewById(R.id.tx_amount);
            TextView tvDate = txView.findViewById(R.id.tx_date);
            TextView tvStatus = txView.findViewById(R.id.tx_status);
            
            final String txid = tx.getString("txid");
            tvTxid.setText("TX: " + txid.substring(0, Math.min(12, txid.length())) + "...");
            
            long timestamp = tx.getLong("timestamp");
            String dateStr = dateFormat.format(new Date(timestamp * 1000));
            tvDate.setText(dateStr);
            
            JSONObject status = tx.getJSONObject("status");
            boolean confirmed = status.optBoolean("confirmed", false);
            tvStatus.setText(confirmed ? "Confirmed" : "Unconfirmed");
            tvStatus.setTextColor(getResources().getColor(
                    confirmed ? R.color.success : R.color.error, null));
            
            JSONArray outputs = tx.getJSONArray("outputs");
            double totalAmount = 0;
            for (int i = 0; i < outputs.length(); i++) {
                JSONObject output = outputs.getJSONObject(i);
                String dst = output.optString("dst", "");
                if (dst.equals(currentAddress)) {
                    String coins = output.optString("coins", "0").replace(",", "");
                    totalAmount += Double.parseDouble(coins);
                }
            }
            
            if (totalAmount > 0) {
                tvAmount.setText(String.format("%.2f AIX", totalAmount));
                tvAmount.setTextColor(getResources().getColor(R.color.success, null));
            } else {
                long fee = tx.optLong("fee", 0);
                tvAmount.setText(String.format("Fee: %.2f", fee / 1000000.0));
                tvAmount.setTextColor(getResources().getColor(R.color.error, null));
            }
            
            txView.setOnClickListener(v -> {
                TransactionDetailFragment detailFragment = TransactionDetailFragment.newInstance(txid);
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, detailFragment)
                        .addToBackStack(null)
                        .commit();
            });
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        layoutTransactions.addView(txView);
    }

    public void refreshWalletList() {
        if (getActivity() != null) {
            getActivity().runOnUiThread(this::loadWallets);
        }
    }

    private void navigateToSend() {
        SendAixFragment sendFragment = SendAixFragment.newInstance();
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, sendFragment)
                .addToBackStack(null)
                .commit();
    }

    private void navigateToReceive() {
        ReceiveAixFragment receiveFragment = ReceiveAixFragment.newInstance();
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, receiveFragment)
                .addToBackStack(null)
                .commit();
    }
    
    private void copyToClipboard(String address) {
        ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("Wallet Address", address);
        clipboard.setPrimaryClip(clip);
        Toast.makeText(getContext(), "Address copied to clipboard", Toast.LENGTH_SHORT).show();
    }
}
