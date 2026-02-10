package com.aixwallet.ui.wallet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.aixwallet.R;
import com.aixwallet.ui.wallet.create.CreateWalletFragment;

public class WalletFragment extends Fragment {

    private Button btnCreateWallet, btnImportWallet;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                            @Nullable ViewGroup container,
                            @Nullable Bundle savedInstanceState) {
        // 使用布局文件创建视图
        View view = inflater.inflate(R.layout.fragment_wallet, container, false);
        
        // 初始化按钮
        btnCreateWallet = view.findViewById(R.id.btn_create_wallet);
        btnImportWallet = view.findViewById(R.id.btn_import_wallet);
        
        // 设置点击事件
        setupClickListeners();
        
        return view;
    }
    
    private void setupClickListeners() {
        btnCreateWallet.setOnClickListener(v -> {
            // 跳转到创建钱包页面
            navigateToCreateWallet();
        });
        
        btnImportWallet.setOnClickListener(v -> {
            // TODO: 实现导入钱包功能
            // 暂时显示提示
        });
    }
    
    private void navigateToCreateWallet() {
        CreateWalletFragment createWalletFragment = new CreateWalletFragment();
        
        // 替换当前Fragment
        getParentFragmentManager()
            .beginTransaction()
            .replace(R.id.fragment_container, createWalletFragment)
            .addToBackStack(null)
            .commit();
    }
}