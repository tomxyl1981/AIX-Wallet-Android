package com.aixwallet.ui.wallet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.wallet.WalletManager;

public class WalletFragment extends Fragment {

    private WalletManager walletManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                            @Nullable ViewGroup container,
                            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_wallet, container, false);
        walletManager = new WalletManager(requireContext());
        checkAndLoadWallet();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        checkAndLoadWallet();
    }

    private void checkAndLoadWallet() {
        if (walletManager.hasWallet() && !walletManager.getWalletAddresses().isEmpty()) {
            navigateToWalletList();
        }
    }

    private void navigateToWalletList() {
        WalletListFragment walletListFragment = new WalletListFragment();
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, walletListFragment)
                .commit();
    }
}