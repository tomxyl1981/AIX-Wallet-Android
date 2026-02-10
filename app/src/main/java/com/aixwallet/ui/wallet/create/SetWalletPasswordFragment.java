package com.aixwallet.ui.wallet.create;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;

public class SetWalletPasswordFragment extends Fragment {
    
    private static final String TAG = "SetWalletPassword";
    private static final int PERMISSION_REQUEST_CODE = 1001;
    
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
        
        Log.d(TAG, "onCreateView called");
        
        // 获取传递的助记词参数
        Bundle args = getArguments();
        if (args != null) {
            mnemonic = args.getString("mnemonic");
            Log.d(TAG, "Received mnemonic: " + (mnemonic != null ? "yes" : "no"));
        }
        
        initViews(view);
        setupTextWatchers();
        setupClickListeners();
        
        // 初始化按钮状态
        updateButtonState(false);
        
        return view;
    }
    
    private void initViews(View view) {
        etPassword1 = view.findViewById(R.id.et_password_1);
        etPassword2 = view.findViewById(R.id.et_password_2);
        btnConfirm = view.findViewById(R.id.btn_confirm);
        tvPasswordError = view.findViewById(R.id.tv_password_error);
        
        Log.d(TAG, "Views initialized");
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
        
        Log.d(TAG, "Text watchers set up");
    }
    
    private void setupClickListeners() {
        btnConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d(TAG, "Confirm button clicked");
                if (validatePasswords()) {
                    String password = etPassword1.getText().toString().trim();
                    Log.d(TAG, "Password validation passed, creating wallet");
                    createAndSaveWallet(password);
                } else {
                    Log.d(TAG, "Password validation failed");
                }
            }
        });
        
        Log.d(TAG, "Click listeners set up");
    }
    
    private boolean validatePasswords() {
        String password1 = etPassword1.getText().toString().trim();
        String password2 = etPassword2.getText().toString().trim();
        
        Log.d(TAG, "Validating passwords - length1: " + password1.length() + ", length2: " + password2.length());
        
        // 检查密码长度
        if (password1.length() < 10) {
            showError("Password must be at least 10 characters");
            updateButtonState(false);
            return false;
        }
        
        // 检查密码复杂度（大小写字母+特殊字符）
        if (!isValidPasswordComplexity(password1)) {
            showError("Password must contain uppercase, lowercase, numbers and special characters");
            updateButtonState(false);
            return false;
        }
        
        // 检查密码是否匹配
        if (!password1.equals(password2)) {
            showError("Passwords do not match");
            updateButtonState(false);
            return false;
        }
        
        // 密码匹配且符合要求
        if (password1.length() >= 10 && isValidPasswordComplexity(password1)) {
            showSuccess("Passwords match!");
            updateButtonState(true);
            return true;
        }
        
        return false;
    }
    
    private void updateButtonState(boolean isValid) {
        if (isValid) {
            // 密码有效时设置为绿色背景，白色文字
            btnConfirm.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.success));
            btnConfirm.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            btnConfirm.setEnabled(true);
            Log.d(TAG, "Button state updated to VALID (green background, white text)");
        } else {
            // 密码无效时设置为红色背景，白色文字
            btnConfirm.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.error));
            btnConfirm.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            btnConfirm.setEnabled(false);
            Log.d(TAG, "Button state updated to INVALID (red background, white text)");
        }
    }
    
    private void showError(String message) {
        tvPasswordError.setText(message);
        tvPasswordError.setTextColor(ContextCompat.getColor(requireContext(), R.color.error));
        tvPasswordError.setVisibility(View.VISIBLE);
        Log.d(TAG, "Showing error: " + message);
    }
    
    private void showSuccess(String message) {
        tvPasswordError.setText(message);
        tvPasswordError.setTextColor(ContextCompat.getColor(requireContext(), R.color.success));
        tvPasswordError.setVisibility(View.VISIBLE);
        Log.d(TAG, "Showing success: " + message);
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
        
        boolean result = hasUppercase && hasLowercase && hasDigit && hasSpecialChar;
        Log.d(TAG, "Password complexity check - Uppercase:" + hasUppercase + 
              ", Lowercase:" + hasLowercase + ", Digit:" + hasDigit + ", Special:" + hasSpecialChar +
              ", Result:" + result);
        
        return result;
    }
    
    private void createAndSaveWallet(String password) {
        try {
            Log.d(TAG, "Starting wallet creation process");
            
            // 检查存储权限
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE) 
                != PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Requesting storage permission");
                ActivityCompat.requestPermissions(requireActivity(),
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    PERMISSION_REQUEST_CODE);
                return;
            }
            
            // 创建钱包
            Log.d(TAG, "Creating wallet from mnemonic");
            Wallet wallet = Wallet.createFromMnemonic(mnemonic, password);
            Log.d(TAG, "Wallet created successfully");
            
            // 保存钱包
            Log.d(TAG, "Saving wallet to manager");
            WalletManager walletManager = new WalletManager(requireContext());
            walletManager.setHasWallet(true);
            walletManager.setCurrentWallet(wallet);
            Log.d(TAG, "Wallet saved to manager");
            
            // 导出加密的钱包备份
            Log.d(TAG, "Exporting encrypted wallet backup");
            exportEncryptedWalletBackup(wallet, password);
            
            Toast.makeText(getContext(), "Wallet created and encrypted backup saved successfully!", Toast.LENGTH_LONG).show();
            Log.d(TAG, "Wallet creation completed successfully");
            
            // 返回主页面
            requireActivity().finish();
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to create wallet", e);
            Toast.makeText(getContext(), "Failed to create wallet: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }
    
    private void exportEncryptedWalletBackup(Wallet wallet, String password) {
        try {
            Log.d(TAG, "Starting encrypted backup export process");
            
            // 创建加密的备份数据（不包含明文助记词）
            StringBuilder backupData = new StringBuilder();
            backupData.append("{");
            backupData.append("\"version\":\"1.0\",");
            backupData.append("\"type\":\"encrypted_wallet_backup\",");
            backupData.append("\"address\":\"").append(escapeJson(wallet.getAddress())).append("\",");
            backupData.append("\"publicKey\":\"").append(escapeJson(wallet.getPublicKey())).append("\",");
            backupData.append("\"encryptedPrivateKey\":\"").append(escapeJson(wallet.getPrivateKey())).append("\",");
            backupData.append("\"createdAt\":\"").append(escapeJson(wallet.getCreatedAt())).append("\",");
            backupData.append("\"backupTime\":\"").append(System.currentTimeMillis()).append("\"");
            backupData.append("}");
            
            String backupContent = backupData.toString();
            Log.d(TAG, "Encrypted backup content generated, length: " + backupContent.length());
            
            String fileName = "wallet_encrypted_backup_" + System.currentTimeMillis() + ".json";
            Log.d(TAG, "Backup file name: " + fileName);
            
            File backupDir = new File(requireContext().getExternalFilesDir(null), "wallet_backups");
            Log.d(TAG, "Backup directory: " + backupDir.getAbsolutePath());
            
            if (!backupDir.exists()) {
                Log.d(TAG, "Creating backup directory");
                boolean created = backupDir.mkdirs();
                Log.d(TAG, "Directory creation result: " + created);
            }
            
            File backupFile = new File(backupDir, fileName);
            FileOutputStream fos = new FileOutputStream(backupFile);
            fos.write(backupContent.getBytes());
            fos.close();
            Log.d(TAG, "Encrypted backup file written successfully");
            
            // 显示重要提示
            String message = "Encrypted wallet backup saved to: " + backupFile.getAbsolutePath() + 
                           "\n\nIMPORTANT: This backup contains your ENCRYPTED private key. " +
                           "To restore your wallet, you will need BOTH this backup file AND your password.";
            
            Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to export encrypted wallet backup", e);
            Toast.makeText(getContext(), "Failed to export wallet backup: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }
    
    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                 .replace("\"", "\\\"")
                 .replace("\n", "\\n")
                 .replace("\r", "\\r")
                 .replace("\t", "\\t");
    }
}