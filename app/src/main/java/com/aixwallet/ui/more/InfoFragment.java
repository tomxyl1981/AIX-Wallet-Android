package com.aixwallet.ui.more;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.model.ServerStats;
import com.aixwallet.utils.NetworkTestUtil;

public class InfoFragment extends Fragment {

    private static final String TAG = "InfoFragment";
    public static final String ARG_SHOW_TYPE = "show_type";
    public static final int SHOW_WALLET_INFO = 0;
    public static final int SHOW_ABOUT_AIX = 1;
    public static final int SHOW_NETWORK_STATUS = 2;

    private TextView tvVersion, tvBuildTime, tvWalletAddress, tvPublicKey, tvCreatedAt, tvAboutAix, tvNetworkStatus;
    private String walletAddress, publicKey, createdAt;
    private boolean showBackupNotice = false;
    private CardView cardAboutAix, cardNetworkStatus, cardWalletInfo, cardSecurityNotice;
    private int showType = SHOW_WALLET_INFO;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView called");
        View view = inflater.inflate(R.layout.fragment_info, container, false);

        initViews(view);
        loadArguments();
        displayContent();

        return view;
    }

    private void initViews(View view) {
        Log.d(TAG, "initViews called");
        tvVersion = view.findViewById(R.id.tv_version);
        tvBuildTime = view.findViewById(R.id.tv_build_time);
        tvWalletAddress = view.findViewById(R.id.tv_wallet_address);
        tvPublicKey = view.findViewById(R.id.tv_public_key);
        tvCreatedAt = view.findViewById(R.id.tv_created_at);
        tvAboutAix = view.findViewById(R.id.tv_about_aix);
        tvNetworkStatus = view.findViewById(R.id.tv_network_status);
        cardAboutAix = view.findViewById(R.id.card_about_aix);
        cardNetworkStatus = view.findViewById(R.id.card_network_status);
        cardWalletInfo = view.findViewById(R.id.card_wallet_info);
        cardSecurityNotice = view.findViewById(R.id.card_security_notice);
    }

    private void loadArguments() {
        Log.d(TAG, "loadArguments called");
        Bundle args = getArguments();
        if (args != null) {
            walletAddress = args.getString("wallet_address");
            publicKey = args.getString("wallet_public_key");
            createdAt = args.getString("wallet_created_at");
            showBackupNotice = args.getBoolean("show_backup_notice", false);
            showType = args.getInt(ARG_SHOW_TYPE, SHOW_WALLET_INFO);

            Log.d(TAG, "Received wallet data - Address: " + (walletAddress != null ? "YES" : "NO") +
                  ", PublicKey: " + (publicKey != null ? "YES" : "NO") +
                  ", CreatedAt: " + (createdAt != null ? "YES" : "NO") +
                  ", ShowBackupNotice: " + showBackupNotice +
                  ", ShowType: " + showType);
        } else {
            Log.d(TAG, "No arguments received");
        }
    }

    private void displayContent() {
        Log.d(TAG, "displayContent called, showType: " + showType);

        switch (showType) {
            case SHOW_ABOUT_AIX:
                showAboutAixOnly();
                break;
            case SHOW_NETWORK_STATUS:
                showNetworkStatusOnly();
                break;
            default:
                showWalletInfo();
                break;
        }
    }

    private void showWalletInfo() {
        Log.d(TAG, "showWalletInfo called");

        cardAboutAix.setVisibility(View.GONE);
        cardNetworkStatus.setVisibility(View.GONE);
        cardWalletInfo.setVisibility(View.VISIBLE);
        cardSecurityNotice.setVisibility(showBackupNotice ? View.VISIBLE : View.GONE);

        tvVersion.setText("Version: 1.0");
        tvBuildTime.setText("Build Time: 2026");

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

    private void showAboutAixOnly() {
        Log.d(TAG, "showAboutAixOnly called");

        cardWalletInfo.setVisibility(View.GONE);
        cardSecurityNotice.setVisibility(View.GONE);
        cardNetworkStatus.setVisibility(View.GONE);
        cardAboutAix.setVisibility(View.VISIBLE);

        String aboutText = "AIX is an innovative blockchain platform designed to provide secure, fast, and decentralized digital asset management. " +
                "Our mission is to make blockchain technology accessible to everyone through an intuitive wallet experience.\n\n" +
                "Key Features:\n" +
                "- Secure wallet management with advanced encryption\n" +
                "- Fast and reliable transactions\n" +
                "- User-friendly interface designed for everyone\n" +
                "- Complete control over your digital assets\n\n" +
                "AIX Wallet allows you to create, manage, and transact with your digital assets safely and conveniently. " +
                "Your private keys are encrypted and stored locally on your device, ensuring only you have access to your funds.\n\n" +
                "Version: 1.0.0\n" +
                "© 2026 AIX Team";

        tvAboutAix.setText(aboutText);

        Log.d(TAG, "About AIX display completed");
    }

    private void showNetworkStatusOnly() {
        Log.d(TAG, "showNetworkStatusOnly called");

        cardWalletInfo.setVisibility(View.GONE);
        cardSecurityNotice.setVisibility(View.GONE);
        cardAboutAix.setVisibility(View.GONE);
        cardNetworkStatus.setVisibility(View.VISIBLE);

        testNetworkConnection();
    }

    private void testNetworkConnection() {
        tvNetworkStatus.setText("Testing network connection...");
        NetworkTestUtil.testNetworkConnection(new NetworkTestUtil.NetworkTestCallback() {
            @Override
            public void onSuccess(ServerStats stats) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        StringBuilder sb = new StringBuilder();
                        sb.append("AIX Status: ").append(stats.getAixStatus()).append("\n");
                        sb.append("Network: ").append(stats.getNetworkStatus()).append("\n");
                        sb.append("Block Height: ").append(stats.getBlockHeight()).append("\n");
                        sb.append("Total Supply: ").append(stats.getTotalSupply());
                        tvNetworkStatus.setText(sb.toString());
                    });
                }
            }

            @Override
            public void onError(String error) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> tvNetworkStatus.setText("Error: " + error));
                }
            }
        });
    }

}