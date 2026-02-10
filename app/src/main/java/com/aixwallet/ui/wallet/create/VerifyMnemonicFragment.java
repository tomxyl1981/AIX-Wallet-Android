package com.aixwallet.ui.wallet.create;

import android.os.Bundle;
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

public class VerifyMnemonicFragment extends Fragment {
    
    private EditText etMnemonicInput;
    private Button btnVerify;
    private TextView tvInstruction;
    private String originalMnemonic;
    private String walletPassword;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                           @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_verify_mnemonic, container, false);
        
        // 获取传递的参数
        Bundle args = getArguments();
        if (args != null) {
            originalMnemonic = args.getString("mnemonic");
            walletPassword = args.getString("password");
        }
        
        initViews(view);
        setupClickListeners();
        
        return view;
    }
    
    private void initViews(View view) {
        etMnemonicInput = view.findViewById(R.id.et_mnemonic_input);
        btnVerify = view.findViewById(R.id.btn_verify);
        tvInstruction = view.findViewById(R.id.tv_instruction);
        
        // 设置提示信息
        tvInstruction.setText("Please enter your 12-word seed phrase in the correct order to verify it has been backed up correctly.");
    }
    
    private void setupClickListeners() {
        btnVerify.setOnClickListener(v -> {
            if (verifyMnemonic()) {
                // 验证成功，创建钱包
                createWallet();
            }
        });
    }
    
    private boolean verifyMnemonic() {
        String inputMnemonic = etMnemonicInput.getText().toString().trim();
        
        if (inputMnemonic.isEmpty()) {
            Toast.makeText(getContext(), "Please enter your seed phrase", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        // 标准化空格处理
        String normalizedOriginal = originalMnemonic.replaceAll("\\s+", " ").trim();
        String normalizedInput = inputMnemonic.replaceAll("\\s+", " ").trim();
        
        if (!normalizedOriginal.equalsIgnoreCase(normalizedInput)) {
            Toast.makeText(getContext(), "Seed phrase does not match. Please try again.", Toast.LENGTH_LONG).show();
            return false;
        }
        
        // 检查单词数量
        String[] words = normalizedInput.split("\\s+");
        if (words.length != 12) {
            Toast.makeText(getContext(), "Seed phrase should contain 12 words", Toast.LENGTH_LONG).show();
            return false;
        }
        
        return true;
    }
    
    private void createWallet() {
        try {
            // 创建钱包
            Wallet wallet = Wallet.createFromMnemonic(originalMnemonic, walletPassword);
            
            // 保存钱包
            WalletManager walletManager = new WalletManager(requireContext());
            walletManager.setHasWallet(true);
            walletManager.setCurrentWallet(wallet);
            
            Toast.makeText(getContext(), "Wallet created successfully!", Toast.LENGTH_SHORT).show();
            
            // 返回主页面或其他适当的操作
            requireActivity().finish(); // 或者导航到钱包主页
            
        } catch (Exception e) {
            Toast.makeText(getContext(), "Failed to create wallet: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}