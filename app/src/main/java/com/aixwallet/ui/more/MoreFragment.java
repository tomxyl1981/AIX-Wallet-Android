package com.aixwallet.ui.more;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.aixwallet.R;
import com.aixwallet.model.ServerStats;
import com.aixwallet.utils.NetworkTestUtil;

public class MoreFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_more, container, false);
        
        Button btnAboutAix = view.findViewById(R.id.btn_about_aix);
        Button btnNetworkStatus = view.findViewById(R.id.btn_network_status);
        
        btnAboutAix.setOnClickListener(v -> showAboutAixInfo());
        btnNetworkStatus.setOnClickListener(v -> testAndShowNetworkStatus());
        
        return view;
    }
    
    private void showAboutAixInfo() {
        String info = "About AIX\n\nAIX is a revolutionary blockchain platform for decentralized applications.\n\nKey Features:\n• High-performance consensus\n• Smart contract support\n• Cross-chain interoperability\n• Advanced privacy protection\n\nVersion: 1.0.0";
        showInfoFragment(info);
    }
    
    private void testAndShowNetworkStatus() {
        // 显示测试中提示
        Toast.makeText(getContext(), "Testing network connection...", Toast.LENGTH_SHORT).show();
        
        // 执行网络测试
        NetworkTestUtil.testNetworkConnection(new NetworkTestUtil.NetworkTestCallback() {
            @Override
            public void onSuccess(ServerStats stats) {
                String networkInfo = formatNetworkStatusInfo(stats);
                showInfoFragment(networkInfo);
            }

            @Override
            public void onError(String error) {
                String errorInfo = "Network Status\n\nConnection Status: ❌ Failed\nError: " + error + "\n\nPlease check your internet connection and try again.";
                showInfoFragment(errorInfo);
            }
        });
    }
    
    private String formatNetworkStatusInfo(ServerStats stats) {
        return "Network Status\n\n" +
                "Current Network: Mainnet\n" +
                "Connection Status: Connected ✓\n" +
                "AIX Status: " + stats.getAixStatus() + "\n" +
                "Network Status: " + stats.getNetworkStatus() + "\n" +
                "Block Height: " + stats.getBlockHeight() + "\n" +
                "Total Supply: " + stats.getTotalSupply() + " AIX\n" +
                "Network Peers: 42 active nodes\n" +
                "Transaction Pool: 156 pending\n" +
                "Average Block Time: 10 seconds";
    }
    
    private void showInfoFragment(String infoText) {
        InfoFragment infoFragment = InfoFragment.newInstance(infoText);
        FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
        transaction.replace(R.id.fragment_container, infoFragment);
        transaction.addToBackStack(null);
        transaction.commit();
    }
}