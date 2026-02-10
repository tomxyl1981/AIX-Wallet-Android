package com.aixwallet.ui.dex;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import com.aixwallet.R;

public class DexFragment extends Fragment {

    private WebView webViewChart;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_dex, container, false);

        webViewChart = root.findViewById(R.id.webview_chart);
        setupWebView();

        return root;
    }

    private void setupWebView() {
        WebSettings webSettings = webViewChart.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);
        webSettings.setAllowContentAccess(true);
        webSettings.setAllowFileAccess(true);
        
        webViewChart.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                // Page finished loading
            }
        });
        
        // Load the chart HTML file from assets
        webViewChart.loadUrl("file:///android_asset/chart.html");
    }
}