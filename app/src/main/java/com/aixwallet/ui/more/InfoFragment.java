package com.aixwallet.ui.more;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;

public class InfoFragment extends Fragment {

    private static final String ARG_INFO_TEXT = "info_text";

    public static InfoFragment newInstance(String infoText) {
        InfoFragment fragment = new InfoFragment();
        Bundle args = new Bundle();
        args.putString(ARG_INFO_TEXT, infoText);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_info, container, false);

        TextView tvInfoContent = view.findViewById(R.id.tv_info_content);
        
        if (getArguments() != null) {
            String infoText = getArguments().getString(ARG_INFO_TEXT);
            tvInfoContent.setText(infoText);
        }

        return view;
    }
}