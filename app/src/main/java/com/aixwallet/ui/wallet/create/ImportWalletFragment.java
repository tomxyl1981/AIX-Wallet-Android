package com.aixwallet.ui.wallet.create;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.crypto.skycoin.MnemonicUtils;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import com.aixwallet.ui.wallet.WalletListFragment;

public class ImportWalletFragment extends Fragment {

    private EditText etMnemonic;
    private Button btnImport;
    private TextView tvValidationMessage;
    private ProgressBar progressBar;
    private WalletManager walletManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_import_wallet, container, false);

        initViews(view);
        setupClickListeners();

        return view;
    }

    private void initViews(View view) {
        etMnemonic = view.findViewById(R.id.et_mnemonic);
        btnImport = view.findViewById(R.id.btn_import);
        tvValidationMessage = view.findViewById(R.id.tv_validation_message);
        progressBar = view.findViewById(R.id.progress_bar);
        walletManager = new WalletManager(requireContext());
    }

    private void setupClickListeners() {
        btnImport.setOnClickListener(v -> {
            importWallet();
        });
    }

    private void importWallet() {
        String input = etMnemonic.getText().toString().trim();
        
        if (input.isEmpty()) {
            showValidationMessage("Please enter your mnemonic phrase", false);
            return;
        }

        String normalizedInput = input.toLowerCase();
        String[] words = normalizedInput.split("\\s+");

        if (words.length != 12) {
            showValidationMessage("Invalid word count: " + words.length + " words (must be exactly 12)", false);
            return;
        }

        StringBuilder errorWords = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (!MnemonicUtils.isValidWord(words[i])) {
                if (errorWords.length() > 0) {
                    errorWords.append(", ");
                }
                errorWords.append("word").append(i + 1);
            }
        }

        if (errorWords.length() > 0) {
            showValidationMessage("Invalid words at positions: " + errorWords.toString(), false);
            return;
        }

        String mnemonic = String.join(" ", words);
        showValidationMessage("Valid mnemonic! Generating wallet address...", true);

        try {
            String address = generateAddressFromMnemonic(mnemonic);
            showAddressDialog(mnemonic, address);
        } catch (Exception e) {
            showValidationMessage("Error generating wallet address: " + e.getMessage(), false);
        }
    }

    private String generateAddressFromMnemonic(String mnemonic) {
        return Wallet.generateAixAddressFromMnemonic(mnemonic);
    }

    private void showAddressDialog(String mnemonic, String address) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_wallet_address, null);
        
        TextView tvAddress = dialogView.findViewById(R.id.tv_wallet_address);
        tvAddress.setText(address);
        
        Button btnConfirm = dialogView.findViewById(R.id.btn_confirm_add);
        Button btnCancel = dialogView.findViewById(R.id.btn_cancel_import);
        
        AlertDialog dialog = new AlertDialog.Builder(requireContext(), R.style.AlertDialogStyle)
                .setView(dialogView)
                .setCancelable(false)
                .create();
        
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            saveWallet(mnemonic, address);
            navigateToWalletList();
        });

        btnCancel.setOnClickListener(v -> {
            dialog.dismiss();
        });

        btnCancel.setBackgroundColor(0xFFF44336);
        btnCancel.setTextColor(0xFFFFFFFF);

        btnConfirm.setBackgroundColor(0xFF4CAF50);
        btnConfirm.setTextColor(0xFFFFFFFF);

        dialog.show();
    }

    private void saveWallet(String mnemonic, String address) {
        // 清除旧钱包（确保私钥格式正确，未加密）
        walletManager.clearWallets();
        
        Wallet wallet = Wallet.importFromMnemonic(mnemonic, "");
        walletManager.addWallet(wallet);
    }

    private void navigateToWalletList() {
        WalletListFragment walletListFragment = new WalletListFragment();
        
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, walletListFragment)
                .commit();
        
        if (getActivity() != null) {
            getActivity().setTitle("Wallet");
        }
    }

    private void showValidationMessage(String message, boolean isSuccess) {
        tvValidationMessage.setText(message);
        tvValidationMessage.setTextColor(isSuccess ? 
                getResources().getColor(R.color.success, null) : 
                getResources().getColor(R.color.error, null));
        tvValidationMessage.setVisibility(View.VISIBLE);
    }
}
