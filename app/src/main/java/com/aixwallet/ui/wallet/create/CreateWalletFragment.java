package com.aixwallet.ui.wallet.create;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.crypto.skycoin.SkycoinWallet;

public class CreateWalletFragment extends Fragment {
    
    private TextView[] mnemonicBlocks;
    private Button btnBackup;
    private String generatedMnemonic;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                           @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_create_wallet, container, false);
        
        // 初始化UI组件
        initViews(view);
        
        // 生成助记词
        generateMnemonic();
        
        // 设置点击事件
        setupClickListeners();
        
        return view;
    }
    
    private void initViews(View view) {
        // 初始化12个助记词块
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
        // 生成12个单词的助记词
        generatedMnemonic = SkycoinWallet.generateMnemonic();
        String[] words = generatedMnemonic.split(" ");
        
        // 显示助记词到各个文本块
        for (int i = 0; i < 12 && i < words.length; i++) {
            mnemonicBlocks[i].setText((i + 1) + ". " + words[i]);
        }
    }
    
    private void setupClickListeners() {
        btnBackup.setOnClickListener(v -> {
            // 显示备份提醒对话框
            showBackupDialog();
        });
    }
    
    private void showBackupDialog() {
        BackupDialogFragment backupDialog = new BackupDialogFragment();
        backupDialog.setOnBackupCompleteListener(mnemonic -> {
            // 备份完成后跳转到验证页面
            navigateToVerifyFragment(mnemonic);
        });
        backupDialog.show(getParentFragmentManager(), "backup_dialog");
    }
    
    private void navigateToVerifyFragment(String mnemonic) {
        // 创建验证Fragment并传递助记词
        VerifyMnemonicFragment verifyFragment = new VerifyMnemonicFragment();
        Bundle args = new Bundle();
        args.putString("mnemonic", mnemonic);
        verifyFragment.setArguments(args);
        
        // 替换当前Fragment
        getParentFragmentManager()
            .beginTransaction()
            .replace(R.id.fragment_container, verifyFragment)
            .addToBackStack(null)
            .commit();
    }
}