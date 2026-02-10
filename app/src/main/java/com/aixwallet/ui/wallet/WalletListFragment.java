package com.aixwallet.ui.wallet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WalletListFragment extends Fragment {

    private ListView lvWallets;
    private CardView cardWalletDetail;
    private TextView tvWalletAddressDetail, tvBalance, tvStatus, tvCreatedAt;
    private WalletManager walletManager;
    private List<String> walletAddresses = new ArrayList<>();
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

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
        walletManager = new WalletManager(requireContext());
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

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(requireContext(), android.R.layout.simple_list_item_1, walletAddresses) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view.findViewById(android.R.id.text1);
                textView.setTextColor(getResources().getColor(R.color.primary_text, null));
                textView.setPadding(32, 32, 32, 32);
                return view;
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
        
        if (wallet != null && wallet.getAddress().equals(address)) {
            cardWalletDetail.setVisibility(View.VISIBLE);
            tvWalletAddressDetail.setText(wallet.getAddress());
            tvBalance.setText(String.format("%.6f AIX", wallet.getBalance()));
            tvStatus.setText("Active");
            tvStatus.setTextColor(getResources().getColor(R.color.success, null));
            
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
        }
    }

    public void refreshWalletList() {
        if (getActivity() != null) {
            getActivity().runOnUiThread(this::loadWallets);
        }
    }
}
