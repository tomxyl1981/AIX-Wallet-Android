package com.aixwallet.ui.wallet.create;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.crypto.MnemonicUtils;

public class ImportWalletFragment extends Fragment {

    private EditText[] wordEditTexts = new EditText[12];
    private Button btnImport, btnBack;
    private TextView tvValidationMessage;
    private ProgressBar progressBar;
    private GridLayout gridMnemonic;

    private static final String BIP39_WORDLIST_URL = "https://raw.githubusercontent.com/bitcoin/bips/master/bip-0039/english.txt";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_import_wallet, container, false);

        initViews(view);
        setupWordInputs();
        setupClickListeners();

        return view;
    }

    private void initViews(View view) {
        int[] wordIds = {
                R.id.et_word_1, R.id.et_word_2, R.id.et_word_3, R.id.et_word_4,
                R.id.et_word_5, R.id.et_word_6, R.id.et_word_7, R.id.et_word_8,
                R.id.et_word_9, R.id.et_word_10, R.id.et_word_11, R.id.et_word_12
        };

        for (int i = 0; i < 12; i++) {
            wordEditTexts[i] = view.findViewById(wordIds[i]);
        }

        btnImport = view.findViewById(R.id.btn_import);
        btnBack = view.findViewById(R.id.btn_back);
        tvValidationMessage = view.findViewById(R.id.tv_validation_message);
        progressBar = view.findViewById(R.id.progress_bar);
        gridMnemonic = view.findViewById(R.id.grid_mnemonic);
    }

    private void setupWordInputs() {
        for (int i = 0; i < 12; i++) {
            final int index = i;
            wordEditTexts[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    validateWord(index);
                    if (s.length() > 0 && !s.toString().endsWith(" ")) {
                        s.append(" ");
                    }
                    moveToNext(index);
                }
            });
        }
    }

    private void validateWord(int index) {
        EditText editText = wordEditTexts[index];
        String word = editText.getText().toString().trim().toLowerCase();

        if (word.isEmpty()) {
            editText.setBackgroundResource(R.drawable.edit_text_background);
            return;
        }

        if (MnemonicUtils.isValidWord(word)) {
            editText.setBackgroundResource(R.drawable.edit_text_background_valid);
        } else {
            editText.setBackgroundResource(R.drawable.edit_text_background_error);
        }
    }

    private void moveToNext(int currentIndex) {
        String text = wordEditTexts[currentIndex].getText().toString();
        if (text.length() >= 1 && currentIndex < 11) {
            wordEditTexts[currentIndex + 1].requestFocus();
        }
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> {
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            }
        });

        btnImport.setOnClickListener(v -> {
            importWallet();
        });
    }

    private void importWallet() {
        StringBuilder mnemonicBuilder = new StringBuilder();
        boolean allFilled = true;
        boolean allValid = true;

        for (int i = 0; i < 12; i++) {
            String word = wordEditTexts[i].getText().toString().trim().toLowerCase();
            if (word.isEmpty()) {
                allFilled = false;
                wordEditTexts[i].setBackgroundResource(R.drawable.edit_text_background_error);
            } else if (!MnemonicUtils.isValidWord(word)) {
                allValid = false;
                wordEditTexts[i].setBackgroundResource(R.drawable.edit_text_background_error);
            } else {
                mnemonicBuilder.append(word).append(" ");
            }
        }

        if (!allFilled) {
            showValidationMessage("Please fill in all 12 words");
            return;
        }

        if (!allValid) {
            showValidationMessage("Invalid mnemonic words found");
            return;
        }

        String mnemonic = mnemonicBuilder.toString().trim();
        showValidationMessage("Import wallet functionality coming soon");
    }

    private void showValidationMessage(String message) {
        tvValidationMessage.setText(message);
        tvValidationMessage.setVisibility(View.VISIBLE);
    }
}
