package com.aixwallet.ui.wallet.create;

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
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;

public class SetWalletPasswordFragment extends Fragment {
    
    private EditText etPassword1, etPassword2;
    private Button btnConfirm;
    private TextView tvPasswordError;
    private String mnemonic;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                           @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_set_wallet_password, container, false);
        
        // 获取传递的助记词参数
        Bundle args = getArguments();
        if (args != null) {
            mnemonic = args.getString("mnemonic");
        }
        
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
                createAndSaveWallet(password);
            }
        });
    }
    
    private boolean validatePasswords() {
        String password1 = etPassword1.getText().toString().trim();
        String password2 = etPassword2.getText().toString().trim();
        
        // 检查密码长度
        if (password1.length() < 10) {
            showError("Password must be at least 10 characters");
            return false;
        }
        
        // 检查密码复杂度（大小写字母+特殊字符）
        if (!isValidPasswordComplexity(password1)) {
            showError("Password must contain uppercase, lowercase, numbers and special characters");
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
    
    private boolean isValidPasswordComplexity(String password) {
        boolean hasUppercase = false;
        boolean hasLowercase = false;
        boolean hasDigit = false;
        boolean hasSpecialChar = false;
        
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) {
                hasUppercase = true;
            } else if (Character.isLowerCase(c)) {
                hasLowercase = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (!Character.isLetterOrDigit(c)) {
                hasSpecialChar = true;
            }
        }
        
        return hasUppercase && hasLowercase && hasDigit && hasSpecialChar;
    }
    
    private void showError(String message) {
        tvPasswordError.setText(message);
        tvPasswordError.setVisibility(View.VISIBLE);
        btnConfirm.setEnabled(false);
    }
    
    private void createAndSaveWallet(String password) {
        try {
            // 创建钱包
            Wallet wallet = Wallet.createFromMnemonic(mnemonic, password);
            
            // 保存钱包
            WalletManager walletManager = new WalletManager(requireContext());
            walletManager.setHasWallet(true);
            walletManager.setCurrentWallet(wallet);
            
            // 导出JSON文件
            exportWalletToJson(wallet, walletManager);
            
            Toast.makeText(getContext(), "Wallet created and saved successfully!", Toast.LENGTH_LONG).show();
            
            // 返回主页面
            requireActivity().finish();
            
        } catch (Exception e) {
            Toast.makeText(getContext(), "Failed to create wallet: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void exportWalletToJson(Wallet wallet, WalletManager walletManager) {
        try {
            // 使用反射调用walletToJson方法
            Method walletToJsonMethod = WalletManager.class.getDeclaredMethod("walletToJson", Wallet.class);
            walletToJsonMethod.setAccessible(true);
            String jsonContent = (String) walletToJsonMethod.invoke(walletManager, wallet);
            
            String fileName = "wallet_backup_" + System.currentTimeMillis() + ".json";
            
            File backupDir = new File(requireContext().getExternalFilesDir(null), "wallet_backups");
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }
            
            File backupFile = new File(backupDir, fileName);
            FileOutputStream fos = new FileOutputStream(backupFile);
            fos.write(jsonContent.getBytes());
            fos.close();
            
            Toast.makeText(getContext(), "Wallet backup saved to: " + backupFile.getAbsolutePath(), Toast.LENGTH_LONG).show();
            
        } catch (Exception e) {
            Toast.makeText(getContext(), "Failed to export wallet backup: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}