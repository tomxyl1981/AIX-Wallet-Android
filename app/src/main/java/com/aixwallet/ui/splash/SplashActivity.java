package com.aixwallet.ui.splash;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

import com.aixwallet.MainActivity;
import com.aixwallet.R;

public class SplashActivity extends AppCompatActivity {
    
    private WebView webView;
    private boolean isTransitioning = false;
    private Handler handler;
    private Runnable autoAdvanceRunnable;
    private static final String TAG = "SplashActivity";
    private static final long AUTO_ADVANCE_DELAY = 3000; // 3 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        webView = findViewById(R.id.webview_splash);
        
        // Setup WebView
        setupWebView();
        
        // Load the splash_demo.html from assets
        webView.loadUrl("file:///android_asset/splash_demo.html");
    }
    
    private void setupWebView() {
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setDisplayZoomControls(false);
        webSettings.setBuiltInZoomControls(false);
        
        // Disable scrolling since we want the whole screen to be clickable
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        
        // Set a client to handle page loading
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                Log.d(TAG, "Page started loading: " + url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                Log.d(TAG, "Page finished loading: " + url);
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                Log.e(TAG, "WebView error: " + errorCode + " - " + description + " - " + failingUrl);
            }
        });
        
        // Set chrome client to handle JavaScript alerts, etc.
        webView.setWebChromeClient(new WebChromeClient());
        
        // Add JavaScript interface to handle navigation from HTML
        webView.addJavascriptInterface(new WebAppInterface(), "Android");
    }
    
    // Interface for JavaScript to communicate with Android
    public class WebAppInterface {
        @JavascriptInterface
        public void navigateToMain() {
            runOnUiThread(() -> {
                if (!isTransitioning) {
                    startMainActivity();
                }
            });
        }
    }

    private void startMainActivity() {
        if (isTransitioning) {
            return;
        }
        
        isTransitioning = true;
        
        // Navigate to main activity
        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
        
        // Add a nice transition
        overridePendingTransition(R.anim.fade_in_scale, R.anim.fade_out_scale);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        // Prevent back button on splash screen
        // Only allow back if not navigating to main activity
        if (!isTransitioning && webView.canGoBack()) {
            webView.goBack();
        } else if (!isTransitioning) {
            super.onBackPressed();
        }
    }
}