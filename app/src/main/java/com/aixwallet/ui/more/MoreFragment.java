package com.aixwallet.ui.more;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;

public class MoreFragment extends Fragment {

    private Button btnAboutAix;
    private Button btnNetworkStatus;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_more, container, false);

        initViews(view);
        setupButtons();

        return view;
    }

    private void initViews(View view) {
        btnAboutAix = view.findViewById(R.id.btn_about_aix);
        btnNetworkStatus = view.findViewById(R.id.btn_network_status);
    }

    private void setupButtons() {
        btnAboutAix.setOnClickListener(v -> navigateToAboutAix());
        btnNetworkStatus.setOnClickListener(v -> navigateToNetworkStatus());
    }

    private void navigateToAboutAix() {
        if (getActivity() != null) {
            Bundle args = new Bundle();
            args.putInt(InfoFragment.ARG_SHOW_TYPE, InfoFragment.SHOW_ABOUT_AIX);
            InfoFragment fragment = new InfoFragment();
            fragment.setArguments(args);
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit();
        }
    }

    private void navigateToNetworkStatus() {
        if (getActivity() != null) {
            Bundle args = new Bundle();
            args.putInt(InfoFragment.ARG_SHOW_TYPE, InfoFragment.SHOW_NETWORK_STATUS);
            InfoFragment fragment = new InfoFragment();
            fragment.setArguments(args);
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit();
        }
    }
}