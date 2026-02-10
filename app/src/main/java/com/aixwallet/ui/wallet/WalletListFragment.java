package com.aixwallet.ui.wallet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import java.util.ArrayList;
import java.util.List;

public class WalletListFragment extends Fragment {

    private ListView lvWallets;
    private WalletManager walletManager;
    private List<String> walletAddresses = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_wallet_list, container, false);

        lvWallets = view.findViewById(R.id.lv_wallets);
        walletManager = new WalletManager(requireContext());

        loadWallets();

        return view;
    }

    private void loadWallets() {
        walletAddresses = walletManager.getWalletAddresses();
        
        if (walletAddresses.isEmpty()) {
            walletAddresses.add("No wallets yet. Tap + to create or import.");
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
    }

    public void refreshWalletList() {
        if (getActivity() != null) {
            getActivity().runOnUiThread(this::loadWallets);
        }
    }
}
