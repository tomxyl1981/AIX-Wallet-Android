package com.aixwallet.ui.wallet;

import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import com.aixwallet.utils.BalanceChecker;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WalletListFragment extends Fragment {

    private ListView lvWallets;
    private CardView cardWalletDetail;
    private TextView tvWalletAddressDetail, tvBalance, tvStatus, tvCreatedAt;
    private ListView lvTransactions;
    private TextView tvTransactionsHeader;
    private WalletManager walletManager;
    private List<String> walletAddresses = new ArrayList<>();
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    private String currentAddress;
    private TransactionAdapter transactionAdapter;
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
        lvWallets = view.findViewById(R.id.lv_wallets);
        cardWalletDetail = view.findViewById(R.id.card_wallet_detail);
        tvWalletAddressDetail = view.findViewById(R.id.tv_wallet_address_detail);
        tvBalance = view.findViewById(R.id.tv_balance);
        tvStatus = view.findViewById(R.id.tv_status);
        tvCreatedAt = view.findViewById(R.id.tv_created_at);
        lvTransactions = view.findViewById(R.id.lv_transactions);
        tvTransactionsHeader = view.findViewById(R.id.tv_transactions_header);
        walletManager = new WalletManager(requireContext());
        transactionAdapter = new TransactionAdapter();
        lvTransactions.setAdapter(transactionAdapter);
    }

    private void loadWallets() {
        List<String> savedAddresses = walletManager.getWalletAddresses();
        
        walletAddresses.clear();
        
        if (savedAddresses.isEmpty()) {
            walletAddresses.add("No wallets yet. Tap + to create or import.");
        } else {
            for (String addr : savedAddresses) {
                if (addr != null && !addr.trim().isEmpty() && !addr.startsWith("No wallets")) {
                    walletAddresses.add(addr);
                }
            }
            if (walletAddresses.isEmpty()) {
                walletAddresses.add("No wallets yet. Tap + to create or import.");
            }
        }

        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>(requireContext(), android.R.layout.simple_list_item_1, walletAddresses) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                TextView textView = (TextView) v.findViewById(android.R.id.text1);
                textView.setTextColor(getResources().getColor(R.color.primary_text, null));
                textView.setPadding(32, 32, 32, 32);
                return v;
            }
        };
        
        lvWallets.setAdapter(adapter);

        lvWallets.setOnItemClickListener((parent, v, position, id) -> {
            if (!walletAddresses.isEmpty() && !walletAddresses.get(0).equals("No wallets yet. Tap + to create or import.")) {
                String address = walletAddresses.get(position);
                showWalletDetail(address);
            }
        });
    }

    private void showWalletDetail(String address) {
        Wallet wallet = walletManager.getCurrentWallet();
        currentAddress = address;
        
        hideTransactions();
        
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
                            tvBalance.setText(String.format("%.2f AIX", balance));
                            tvStatus.setText("Active");
                            tvStatus.setTextColor(getResources().getColor(R.color.success, null));
                        });
                    }
                }

                @Override
                public void onError(String error) {
                    if (getActivity() != null && currentAddress.equals(address)) {
                        getActivity().runOnUiThread(() -> {
                            tvBalance.setText("Error loading balance");
                            tvStatus.setText("Offline");
                            tvStatus.setTextColor(getResources().getColor(R.color.error, null));
                        });
                    }
                }
            });

            loadTransactions(address);
        }
    }

    private void hideTransactions() {
        tvTransactionsHeader.setVisibility(View.GONE);
        lvTransactions.setVisibility(View.GONE);
        transactionAdapter.clear();
    }

    private void loadTransactions(String address) {
        new LoadTransactionsTask().execute(address);
    }

    private class LoadTransactionsTask extends AsyncTask<String, Void, String> {
        @Override
        protected String doInBackground(String... addresses) {
            String address = addresses[0];
            String url = String.format(TRANSACTIONS_API_URL, address);
            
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
            if (getActivity() == null || !currentAddress.equals(result)) return;
            
            try {
                JSONArray transactions = new JSONArray(result);
                if (transactions.length() > 0) {
                    transactionAdapter.clear();
                    for (int i = 0; i < transactions.length(); i++) {
                        JSONObject tx = transactions.getJSONObject(i);
                        transactionAdapter.addTransaction(tx);
                    }
                    tvTransactionsHeader.setVisibility(View.VISIBLE);
                    lvTransactions.setVisibility(View.VISIBLE);
                } else {
                    hideTransactions();
                }
            } catch (Exception e) {
                hideTransactions();
            }
        }
    }

    private class TransactionAdapter extends BaseAdapter {
        private List<JSONObject> transactions = new ArrayList<>();

        void addTransaction(JSONObject tx) {
            transactions.add(tx);
        }

        void clear() {
            transactions.clear();
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return transactions.size();
        }

        @Override
        public Object getItem(int position) {
            return transactions.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_transaction, parent, false);
            }
            
            try {
                JSONObject tx = transactions.get(position);
                TextView tvTxid = convertView.findViewById(R.id.tx_id);
                TextView tvAmount = convertView.findViewById(R.id.tx_amount);
                TextView tvDate = convertView.findViewById(R.id.tx_date);
                TextView tvStatus = convertView.findViewById(R.id.tx_status);
                
                String txid = tx.getString("txid");
                tvTxid.setText("TX: " + txid.substring(0, Math.min(16, txid.length())) + "...");
                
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
                        String coins = output.optString("coins", "0");
                        coins = coins.replace(",", "");
                        totalAmount += Double.parseDouble(coins);
                    }
                }
                
                if (totalAmount > 0) {
                    tvAmount.setText(String.format("%.2f AIX", totalAmount));
                } else {
                    long fee = tx.optLong("fee", 0);
                    tvAmount.setText(String.format("Fee: %.2f", fee / 1000000.0));
                }
                
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            return convertView;
        }
    }

    public void refreshWalletList() {
        if (getActivity() != null) {
            getActivity().runOnUiThread(this::loadWallets);
        }
    }
}
