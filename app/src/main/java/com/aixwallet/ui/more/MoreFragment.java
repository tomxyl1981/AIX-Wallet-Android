package com.aixwallet.ui.more;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.aixwallet.R;

public class MoreFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_more, container, false);
        
        Button btnAboutAix = view.findViewById(R.id.btn_about_aix);
        Button btnNetworkStatus = view.findViewById(R.id.btn_network_status);
        
        btnAboutAix.setOnClickListener(v -> showAboutAixInfo());
        btnNetworkStatus.setOnClickListener(v -> showNetworkStatusInfo());
        
        return view;
    }
    
    private void showAboutAixInfo() {
        String info = "About AIX\n\nAIX is a revolutionary blockchain platform for decentralized applications.\n\nKey Features:\n• High-performance consensus\n• Smart contract support\n• Cross-chain interoperability\n• Advanced privacy protection\n\nVersion: 1.0.0";
        showInfoFragment(info);
    }
    
    private void showNetworkStatusInfo() {
        String info = "Network Status\n\nCurrent Network: Mainnet\nConnection Status: Connected ✓\nBlock Height: 1,234,567\nNetwork Peers: 42 active nodes\nTransaction Pool: 156 pending\nAverage Block Time: 10 seconds";
        showInfoFragment(info);
    }
    
    private void showInfoFragment(String infoText) {
        InfoFragment infoFragment = InfoFragment.newInstance(infoText);
        FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
        transaction.replace(R.id.fragment_container, infoFragment);
        transaction.addToBackStack(null);
        transaction.commit();
    }
}
