package com.aixwallet.ui.wallet.create;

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

public class ImportWalletFragment extends Fragment {

    private EditText etMnemonic, etPassword;
    private Button btnShowSeed, btnImport, btnBack;
    private TextView tvMnemonicRevealed, tvValidationMessage;
    private ProgressBar progressBar;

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
        etPassword = view.findViewById(R.id.et_password);
        btnShowSeed = view.findViewById(R.id.btn_show_seed);
        btnImport = view.findViewById(R.id.btn_import);
        btnBack = view.findViewById(R.id.btn_back);
        tvMnemonicRevealed = view.findViewById(R.id.tv_mnemonic_revealed);
        tvValidationMessage = view.findViewById(R.id.tv_validation_message);
        progressBar = view.findViewById(R.id.progress_bar);
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> {
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            }
        });

        btnShowSeed.setOnClickListener(v -> {
            String mnemonic = etMnemonic.getText().toString().trim();
            if (!mnemonic.isEmpty()) {
                tvMnemonicRevealed.setText(mnemonic);
            }
        });

        btnImport.setOnClickListener(v -> {
            importWallet();
        });
    }

    private void importWallet() {
        String mnemonic = etMnemonic.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (mnemonic.isEmpty()) {
            showValidationMessage("Please enter seed phrase");
            return;
        }

        if (password.isEmpty()) {
            showValidationMessage("Please enter password");
            return;
        }

        showValidationMessage("Import wallet functionality coming soon");
    }

    private void showValidationMessage(String message) {
        tvValidationMessage.setText(message);
        tvValidationMessage.setVisibility(View.VISIBLE);
    }
}
