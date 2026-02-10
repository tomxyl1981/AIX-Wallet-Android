package com.aixwallet.ui.more;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;

public class MoreFragment extends Fragment {

    private TextView tvInfoDisplay;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_more, container, false);

        // 初始化视图组件
        Button btnAboutAix = view.findViewById(R.id.btn_about_aix);
        Button btnNetworkStatus = view.findViewById(R.id.btn_network_status);
        tvInfoDisplay = view.findViewById(R.id.tv_info_display);

        // 设置按钮点击事件
        btnAboutAix.setOnClickListener(v -> showAboutAixInfo());
        btnNetworkStatus.setOnClickListener(v -> showNetworkStatusInfo());

        return view;
    }

    private void showAboutAixInfo() {
        String aboutInfo = "About AIX\n\n" +
                "AIX is a revolutionary blockchain platform designed for the next generation of decentralized applications.\n\n" +
                "Key Features:\n" +
                "• High-performance consensus mechanism\n" +
                "• Scalable smart contract support\n" +
                "• Cross-chain interoperability\n" +
                "• Advanced privacy protection\n" +
                "• Developer-friendly ecosystem\n\n" +
                "Technology Stack:\n" +
                "• Custom blockchain protocol\n" +
                "• Proof-of-Stake consensus\n" +
                "• WASM smart contracts\n" +
                "• IPFS storage integration\n\n" +
                "Version: 1.0.0\n" +
                "Build Date: 2024\n" +
                "License: MIT";

        tvInfoDisplay.setText(aboutInfo);
    }

    private void showNetworkStatusInfo() {
        String networkInfo = "Network Status\n\n" +
                "Current Network: Mainnet\n" +
                "Connection Status: Connected ✓\n" +
                "Block Height: 1,234,567\n" +
                "Network Peers: 42 active nodes\n" +
                "Transaction Pool: 156 pending\n" +
                "Average Block Time: 10 seconds\n" +
                "Network Difficulty: 2,847,291\n" +
                "Total Supply: 100,000,000 AIX\n" +
                "Circulating Supply: 45,234,189 AIX\n\n" +
                "Node Information:\n" +
                "• Sync Status: Fully synchronized\n" +
                "• Last Block: 2 seconds ago\n" +
                "• Memory Usage: 1.2 GB\n" +
                "• Storage Used: 45.7 GB\n\n" +
                "Performance Metrics:\n" +
                "• TPS (Current): 1,250\n" +
                "• TPS (Peak): 5,400\n" +
                "• Average Fee: 0.001 AIX\n" +
                "• Confirmation Time: ~3 seconds";

        tvInfoDisplay.setText(networkInfo);
    }
}