package com.aixwallet.ui.more;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;

public class InfoFragment extends Fragment {
    
    private static final String TAG = "InfoFragment";
    
    private TextView tvVersion, tvBuildTime, tvWalletAddress, tvPublicKey, tvCreatedAt;
    private String walletAddress, publicKey, createdAt;
    private boolean showBackupNotice = false;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView called");
        View view = inflater.inflate(R.layout.fragment_info, container, false);
        
        initViews(view);
        loadArguments();
        displayWalletInfo();
        
        return view;
    }
    
    private void initViews(View view) {
        Log.d(TAG, "initViews called");
        tvVersion = view.findViewById(R.id.tv_version);
        tvBuildTime = view.findViewById(R.id.tv_build_time);
        tvWalletAddress = view.findViewById(R.id.tv_wallet_address);
        tvPublicKey = view.findViewById(R.id.tv_public_key);
        tvCreatedAt = view.findViewById(R.id.tv_created_at);
    }
    
    private void loadArguments() {
        Log.d(TAG, "loadArguments called");
        Bundle args = getArguments();
        if (args != null) {
            walletAddress = args.getString("wallet_address");
            publicKey = args.getString("wallet_public_key");
            createdAt = args.getString("wallet_created_at");
            showBackupNotice = args.getBoolean("show_backup_notice", false);
            
            Log.d(TAG, "Received wallet data - Address: " + (walletAddress != null ? "YES" : "NO") + 
                  ", PublicKey: " + (publicKey != null ? "YES" : "NO") + 
                  ", CreatedAt: " + (createdAt != null ? "YES" : "NO") +
                  ", ShowBackupNotice: " + showBackupNotice);
        } else {
            Log.d(TAG, "No arguments received");
        }
    }
    
    private void displayWalletInfo() {
        Log.d(TAG, "displayWalletInfo called");
        
        // 显示应用版本信息（使用静态文本）
        tvVersion.setText("Version: 1.0.0");
        tvBuildTime.setText("Build Time: 2024");
        
        // 显示钱包信息（如果有）
        if (walletAddress != null) {
            tvWalletAddress.setText("Address: " + walletAddress);
            tvWalletAddress.setVisibility(View.VISIBLE);
        } else {
            tvWalletAddress.setVisibility(View.GONE);
        }
        
        if (publicKey != null) {
            tvPublicKey.setText("Public Key: " + publicKey);
            tvPublicKey.setVisibility(View.VISIBLE);
        } else {
            tvPublicKey.setVisibility(View.GONE);
        }
        
        if (createdAt != null) {
            tvCreatedAt.setText("Created: " + createdAt);
            tvCreatedAt.setVisibility(View.VISIBLE);
        } else {
            tvCreatedAt.setVisibility(View.GONE);
        }
        
        Log.d(TAG, "Wallet info display completed");
    }
    
}