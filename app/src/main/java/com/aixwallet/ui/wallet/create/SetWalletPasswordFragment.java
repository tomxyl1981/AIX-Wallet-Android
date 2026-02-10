package com.aixwallet.ui.wallet.create;

import android.Manifest;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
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
import androidx.fragment.app.FragmentTransaction;
import com.aixwallet.R;
import com.aixwallet.ui.more.InfoFragment;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;

public class SetWalletPasswordFragment extends Fragment {
    
    private static final String TAG = "SetWalletPassword";
    private static final int PERMISSION_REQUEST_CODE = 1001;
    private static final String PREFS_NAME = "wallet_prefs";
    private static final String KEY_WALLET_CREATED_SHOWN = "wallet_created_shown";
    
    private EditText etPassword1, etPassword2;
    private Button btnConfirm;
    private TextView tvPasswordError;
    private String mnemonic;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                           @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "=== onCreateView START ===");
        View view = inflater.inflate(R.layout.fragment_set_wallet_password, container, false);
        
        Log.d(TAG, "View inflated successfully");
        
        // 获取传递的助记词参数
        Bundle args = getArguments();
        if (args != null) {
            mnemonic = args.getString("mnemonic");
            Log.d(TAG, "Received mnemonic: " + (mnemonic != null ? mnemonic.substring(0, Math.min(10, mnemonic.length())) + "..." : "NULL"));
        } else {
            Log.e(TAG, "Arguments bundle is NULL!");
        }
        
        initViews(view);
        setupTextWatchers();
        setupClickListeners();
        
        // 初始化按钮状态为禁用
        updateButtonState(false);
        
        Log.d(TAG, "=== onCreateView END ===");
        return view;
    }
    
    private void initViews(View view) {
        Log.d(TAG, "initViews called");
        etPassword1 = view.findViewById(R.id.et_password_1);
        etPassword2 = view.findViewById(R.id.et_password_2);
        btnConfirm = view.findViewById(R.id.btn_confirm);
        tvPasswordError = view.findViewById(R.id.tv_password_error);
        
        Log.d(TAG, "Views found - etPassword1: " + (etPassword1 != null) + 
              ", etPassword2: " + (etPassword2 != null) + 
              ", btnConfirm: " + (btnConfirm != null) + 
              ", tvPasswordError: " + (tvPasswordError != null));
    }
    
    private void setupTextWatchers() {
        Log.d(TAG, "setupTextWatchers called");
        TextWatcher passwordWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                Log.d(TAG, "Text changed, validating passwords...");
                validatePasswords();
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        };
        
        if (etPassword1 != null) etPassword1.addTextChangedListener(passwordWatcher);
        if (etPassword2 != null) etPassword2.addTextChangedListener(passwordWatcher);
        
        Log.d(TAG, "Text watchers set up completed");
    }
    
    private void setupClickListeners() {
        Log.d(TAG, "setupClickListeners called");
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Log.d(TAG, "=== BUTTON CLICKED ===");
                    Log.d(TAG, "Button enabled: " + btnConfirm.isEnabled());
                    Log.d(TAG, "Current password1: " + (etPassword1 != null ? etPassword1.getText().toString() : "NULL"));
                    Log.d(TAG, "Current password2: " + (etPassword2 != null ? etPassword2.getText().toString() : "NULL"));
                    
                    // 再次验证密码（防止状态不同步）
                    Log.d(TAG, "Calling validatePasswords...");
                    if (validatePasswords()) {
                        String password = etPassword1.getText().toString().trim();
                        Log.d(TAG, "Password validation PASSED, calling createAndSaveWallet");
                        createAndSaveWallet(password);
                    } else {
                        Log.d(TAG, "Password validation FAILED on click");
                        // 更新按钮状态以反映当前验证结果
                        updateButtonState(false);
                    }
                    Log.d(TAG, "=== BUTTON CLICK HANDLER END ===");
                }
            });
            Log.d(TAG, "Click listener attached to button");
        } else {
            Log.e(TAG, "btnConfirm is NULL, cannot set click listener!");
        }
        
        Log.d(TAG, "setupClickListeners completed");
    }
    
    private boolean validatePasswords() {
        Log.d(TAG, "validatePasswords called");
        if (etPassword1 == null || etPassword2 == null) {
            Log.e(TAG, "EditText views are NULL!");
            return false;
        }
        
        String password1 = etPassword1.getText().toString().trim();
        String password2 = etPassword2.getText().toString().trim();
        
        Log.d(TAG, "Validating passwords - length1: " + password1.length() + ", length2: " + password2.length());
        Log.d(TAG, "Password1 content: " + (password1.isEmpty() ? "EMPTY" : "NOT_EMPTY"));
        Log.d(TAG, "Password2 content: " + (password2.isEmpty() ? "EMPTY" : "NOT_EMPTY"));
        
        // 检查密码长度
        if (password1.length() < 10) {
            Log.d(TAG, "Password too short: " + password1.length());
            showError("Password must be at least 10 characters");
            updateButtonState(false);
            return false;
        }
        
        // 检查密码复杂度（大小写字母+特殊字符）
        if (!isValidPasswordComplexity(password1)) {
            Log.d(TAG, "Password complexity check failed");
            showError("Password must contain uppercase, lowercase, numbers and special characters");
            updateButtonState(false);
            return false;
        }
        
        // 检查密码是否匹配
        if (!password1.equals(password2)) {
            Log.d(TAG, "Passwords don't match");
            showError("Passwords do not match");
            updateButtonState(false);
            return false;
        }
        
        // 密码匹配且符合要求
        if (password1.length() >= 10 && isValidPasswordComplexity(password1)) {
            Log.d(TAG, "ALL VALIDATIONS PASSED - Passwords match and meet requirements");
            showSuccess("Passwords match!");
            updateButtonState(true);
            return true;
        }
        
        Log.d(TAG, "Validation fell through to default case");
        updateButtonState(false);
        return false;
    }
    
    private void updateButtonState(boolean isValid) {
        Log.d(TAG, "updateButtonState called with isValid=" + isValid);
        if (btnConfirm == null) {
            Log.e(TAG, "btnConfirm is NULL in updateButtonState!");
            return;
        }
        
        if (isValid) {
            // 密码有效时设置文字为绿色，启用按钮
            btnConfirm.setTextColor(ContextCompat.getColor(requireContext(), R.color.success));
            btnConfirm.setEnabled(true);
            Log.d(TAG, "Button state updated to VALID (green text, ENABLED)");
        } else {
            // 密码无效时设置文字为红色，禁用按钮
            btnConfirm.setTextColor(ContextCompat.getColor(requireContext(), R.color.error));
            btnConfirm.setEnabled(false);
            Log.d(TAG, "Button state updated to INVALID (red text, DISABLED)");
        }
    }
    
    private void showError(String message) {
        Log.d(TAG, "showError called with: " + message);
        if (tvPasswordError != null) {
            tvPasswordError.setText(message);
            tvPasswordError.setTextColor(ContextCompat.getColor(requireContext(), R.color.error));
            tvPasswordError.setVisibility(View.VISIBLE);
        }
        Log.d(TAG, "Error message displayed");
    }
    
    private void showSuccess(String message) {
        Log.d(TAG, "showSuccess called with: " + message);
        if (tvPasswordError != null) {
            tvPasswordError.setText(message);
            tvPasswordError.setTextColor(ContextCompat.getColor(requireContext(), R.color.success));
            tvPasswordError.setVisibility(View.VISIBLE);
        }
        Log.d(TAG, "Success message displayed");
    }
    
    private boolean isValidPasswordComplexity(String password) {
        Log.d(TAG, "isValidPasswordComplexity checking: " + password);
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
        Log.d(TAG, "=== createAndSaveWallet START ===");
        Log.d(TAG, "Password received: " + (password != null ? "LENGTH=" + password.length() : "NULL"));
        Log.d(TAG, "Mnemonic available: " + (mnemonic != null ? "YES" : "NO"));
        
        try {
            Log.d(TAG, "Creating wallet from mnemonic...");
            // 创建钱包
            if (mnemonic == null || mnemonic.isEmpty()) {
                Log.e(TAG, "Mnemonic is NULL or empty!");
                Toast.makeText(getContext(), "Error: Mnemonic not available", Toast.LENGTH_LONG).show();
                return;
            }
            
            Wallet wallet = Wallet.createFromMnemonic(mnemonic, password);
            Log.d(TAG, "Wallet created successfully - Address: " + wallet.getAddress());
            
            // 保存钱包
            Log.d(TAG, "Saving wallet to manager...");
            WalletManager walletManager = new WalletManager(requireContext());
            walletManager.setHasWallet(true);
            walletManager.setCurrentWallet(wallet);
            Log.d(TAG, "Wallet saved to manager");
            
            // 标记钱包已创建（用于控制InfoFragment的显示逻辑）
            SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, 0);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean(KEY_WALLET_CREATED_SHOWN, true);
            editor.apply();
            Log.d(TAG, "Wallet creation flag saved");
            
            // 导出加密的钱包备份
            Log.d(TAG, "Exporting encrypted wallet backup...");
            exportEncryptedWalletBackup(wallet, password);
            
            // 显示成功对话框
            Log.d(TAG, "Showing success dialog...");
            showSuccessDialog(wallet);
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to create wallet", e);
            Log.e(TAG, "Exception message: " + e.getMessage());
            Log.e(TAG, "Exception class: " + e.getClass().getSimpleName());
            Toast.makeText(getContext(), "Failed to create wallet: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
        Log.d(TAG, "=== createAndSaveWallet END ===");
    }
    
    private void showSuccessDialog(Wallet wallet) {
        Log.d(TAG, "showSuccessDialog called");
        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("Wallet Created Successfully!")
                  .setMessage("Your wallet has been created successfully!\n\n" +
                             "Wallet Address: " + wallet.getAddress() + "\n\n" +
                             "⚠️ IMPORTANT: Please backup your encrypted wallet file to a secure device.\n" +
                             "You need BOTH the backup file AND your password to restore your wallet.")
                  .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                      @Override
                      public void onClick(DialogInterface dialog, int which) {
                          Log.d(TAG, "User dismissed success dialog");
                          // 跳转到InfoFragment显示钱包信息
                          navigateToInfoFragment(wallet);
                          dialog.dismiss();
                      }
                  })
                  .setCancelable(false);
            
            AlertDialog dialog = builder.create();
            dialog.show();
            
            Log.d(TAG, "Success dialog displayed");
        } catch (Exception e) {
            Log.e(TAG, "Failed to show success dialog", e);
            // 如果对话框失败，回退到Toast
            Toast.makeText(getContext(), "Wallet created successfully! Please backup your wallet.", Toast.LENGTH_LONG).show();
            navigateToInfoFragment(wallet);
        }
    }
    
    private void navigateToInfoFragment(Wallet wallet) {
        try {
            Log.d(TAG, "Creating InfoFragment with wallet data");
            InfoFragment infoFragment = new InfoFragment();
            
            // 传递钱包信息到InfoFragment
            Bundle args = new Bundle();
            args.putString("wallet_address", wallet.getAddress());
            args.putString("wallet_public_key", wallet.getPublicKey());
            args.putString("wallet_created_at", wallet.getCreatedAt());
            args.putBoolean("show_backup_notice", true); // 标记需要显示备份提醒
            infoFragment.setArguments(args);
            
            // 替换当前Fragment
            FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
            transaction.replace(R.id.fragment_container, infoFragment);
            transaction.addToBackStack(null);
            transaction.commit();
            
            Log.d(TAG, "Navigation to InfoFragment completed");
        } catch (Exception e) {
            Log.e(TAG, "Failed to navigate to InfoFragment", e);
            Toast.makeText(getContext(), "Failed to navigate to wallet info: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void exportEncryptedWalletBackup(Wallet wallet, String password) {
        Log.d(TAG, "exportEncryptedWalletBackup called");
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
            Log.d(TAG, "Writing to file: " + backupFile.getAbsolutePath());
            FileOutputStream fos = new FileOutputStream(backupFile);
            fos.write(backupContent.getBytes());
            fos.close();
            Log.d(TAG, "Encrypted backup file written successfully");
            
            // 注意：这里不再显示Toast，而是通过对话框统一显示信息
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to export encrypted wallet backup", e);
            Log.e(TAG, "Export exception: " + e.getMessage());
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