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
import com.aixwallet.crypto.skycoin.MnemonicUtils;

public class ImportWalletFragment extends Fragment {

    private EditText etMnemonic;
    private Button btnImport;
    private TextView tvValidationMessage;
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
        btnImport = view.findViewById(R.id.btn_import);
        tvValidationMessage = view.findViewById(R.id.tv_validation_message);
        progressBar = view.findViewById(R.id.progress_bar);
    }

    private void setupClickListeners() {
        btnImport.setOnClickListener(v -> {
            importWallet();
        });
    }

    private void importWallet() {
        String input = etMnemonic.getText().toString().trim();
        
        if (input.isEmpty()) {
            showValidationMessage("Please enter your mnemonic phrase");
            return;
        }

        String normalizedInput = input.toLowerCase();
        String[] words = normalizedInput.split("\\s+");

        if (words.length != 12) {
            showValidationMessage("Invalid word count: " + words.length + " words (must be exactly 12)");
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
            showValidationMessage("Invalid words at positions: " + errorWords.toString());
            return;
        }

        String mnemonic = String.join(" ", words);
        showValidationMessage("Valid mnemonic! Import functionality coming soon.");
    }

    private void showValidationMessage(String message) {
        tvValidationMessage.setText(message);
        tvValidationMessage.setVisibility(View.VISIBLE);
    }
}
