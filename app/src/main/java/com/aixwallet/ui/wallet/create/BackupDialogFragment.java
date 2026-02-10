package com.aixwallet.ui.wallet.create;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import com.aixwallet.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class BackupDialogFragment extends DialogFragment {
    
    private EditText etPassword1, etPassword2;
    private Button btnConfirm;
    private TextView tvPasswordError;
    
    private OnBackupCompleteListener backupListener;
    
    public interface OnBackupCompleteListener {
        void onBackupComplete(String mnemonic);
    }
    
    public void setOnBackupCompleteListener(OnBackupCompleteListener listener) {
        this.backupListener = listener;
    }
    
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Set Wallet Password")
            .setMessage("Please enter a password to protect your wallet")
            .setPositiveButton("Confirm", null)
            .setNegativeButton("Cancel", (dialog, which) -> dismiss());
            
        return builder.create();
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                           @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_backup_wallet, container, false);
        
        initViews(view);
        setupTextWatchers();
        setupClickListeners();
        
        return view;
    }
    
    private void initViews(View view) {
        etPassword1 = view.findViewById(R.id.et_password_1);
        etPassword2 = view.findViewById(R.id.et_password_2);
        btnConfirm = view.findViewById(R.id.btn_confirm);
        tvPasswordError = view.findViewById(R.id.tv_password_error);
    }
    
    private void setupTextWatchers() {
        TextWatcher passwordWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                validatePasswords();
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        };
        
        etPassword1.addTextChangedListener(passwordWatcher);
        etPassword2.addTextChangedListener(passwordWatcher);
    }
    
    private void setupClickListeners() {
        btnConfirm.setOnClickListener(v -> {
            if (validatePasswords()) {
                String password = etPassword1.getText().toString().trim();
                if (backupListener != null) {
                    backupListener.onBackupComplete(password);
                }
                dismiss();
            }
        });
    }
    
    private boolean validatePasswords() {
        String password1 = etPassword1.getText().toString().trim();
        String password2 = etPassword2.getText().toString().trim();
        
        // 检查密码长度
        if (password1.length() < 6) {
            showError("Password must be at least 6 characters");
            return false;
        }
        
        // 检查密码是否匹配
        if (!password1.equals(password2)) {
            showError("Passwords do not match");
            return false;
        }
        
        // 清除错误信息
        tvPasswordError.setVisibility(View.GONE);
        btnConfirm.setEnabled(true);
        return true;
    }
    
    private void showError(String message) {
        tvPasswordError.setText(message);
        tvPasswordError.setVisibility(View.VISIBLE);
        btnConfirm.setEnabled(false);
    }
}