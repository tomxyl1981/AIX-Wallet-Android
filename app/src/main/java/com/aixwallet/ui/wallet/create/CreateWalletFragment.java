package com.aixwallet.ui.wallet.create;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.aixwallet.R;
import com.aixwallet.crypto.skycoin.SkycoinWallet;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import com.aixwallet.ui.wallet.WalletListFragment;

public class CreateWalletFragment extends Fragment {
    
    private static final String TAG = "CreateWalletFragment";
    
    private TextView[] mnemonicBlocks;
    private Button btnBackup;
    private String generatedMnemonic;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                           @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_create_wallet, container, false);
        
        initViews(view);
        generateMnemonic();
        setupClickListeners();
        
        return view;
    }
    
    private void initViews(View view) {
        mnemonicBlocks = new TextView[12];
        mnemonicBlocks[0] = view.findViewById(R.id.tv_mnemonic_1);
        mnemonicBlocks[1] = view.findViewById(R.id.tv_mnemonic_2);
        mnemonicBlocks[2] = view.findViewById(R.id.tv_mnemonic_3);
        mnemonicBlocks[3] = view.findViewById(R.id.tv_mnemonic_4);
        mnemonicBlocks[4] = view.findViewById(R.id.tv_mnemonic_5);
        mnemonicBlocks[5] = view.findViewById(R.id.tv_mnemonic_6);
        mnemonicBlocks[6] = view.findViewById(R.id.tv_mnemonic_7);
        mnemonicBlocks[7] = view.findViewById(R.id.tv_mnemonic_8);
        mnemonicBlocks[8] = view.findViewById(R.id.tv_mnemonic_9);
        mnemonicBlocks[9] = view.findViewById(R.id.tv_mnemonic_10);
        mnemonicBlocks[10] = view.findViewById(R.id.tv_mnemonic_11);
        mnemonicBlocks[11] = view.findViewById(R.id.tv_mnemonic_12);
        
        btnBackup = view.findViewById(R.id.btn_backup);
    }
    
    private void generateMnemonic() {
        generatedMnemonic = SkycoinWallet.generateMnemonic();
        String[] words = generatedMnemonic.split(" ");
        
        for (int i = 0; i < 12 && i < words.length; i++) {
            mnemonicBlocks[i].setText((i + 1) + ". " + words[i]);
        }
    }
    
    private void setupClickListeners() {
        btnBackup.setOnClickListener(v -> createWalletAndNavigate());
    }
    
    private void createWalletAndNavigate() {
        try {
            Log.d(TAG, "Creating wallet...");
            
            Wallet wallet = Wallet.createFromMnemonic(generatedMnemonic, "");
            Log.d(TAG, "Wallet created - Address: " + wallet.getAddress());
            
            WalletManager walletManager = new WalletManager(requireContext());
            walletManager.addWallet(wallet);
            
            Toast.makeText(getContext(), "Wallet created: " + wallet.getAddress(), Toast.LENGTH_LONG).show();
            
            navigateToWalletList();
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to create wallet", e);
            Toast.makeText(getContext(), "Failed to create wallet: " + e.getMessage(), Toast.LENGTH_LONG).show();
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