package com.aixwallet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.aixwallet.R;
import com.aixwallet.wallet.WalletManager;
import com.aixwallet.ui.wallet.WalletFragment;
import com.aixwallet.ui.dex.DexFragment;
import com.aixwallet.ui.discovery.DiscoveryFragment;
import com.aixwallet.ui.more.MoreFragment;

public class MainActivity extends AppCompatActivity {
    private WalletManager walletManager;
    private BottomNavigationView bottomNavigationView;

    // Maintain fragment instances to preserve state
    private WalletFragment walletFragment;
    private DexFragment dexFragment;
    private DiscoveryFragment discoveryFragment;
    private MoreFragment moreFragment;

    private static final String ACTION_UPDATE_LANGUAGE = "com.aixwallet.UPDATE_LANGUAGE";

    private BroadcastReceiver languageChangeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_UPDATE_LANGUAGE.equals(intent.getAction())) {
                // Re-create the activity to apply the new language
                recreate();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize wallet manager
        walletManager = new WalletManager(this);

        // Setup bottom navigation
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        
        // Set default selection
        bottomNavigationView.setSelectedItemId(R.id.navigation_wallet);
        
        bottomNavigationView.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment fragment = null;
                int itemId = item.getItemId();

                if (itemId == R.id.navigation_wallet) {
                    if (walletFragment == null) {
                        walletFragment = new WalletFragment();
                    }
                    fragment = walletFragment;
                } else if (itemId == R.id.navigation_dex) {
                    if (dexFragment == null) {
                        dexFragment = new DexFragment();
                    }
                    fragment = dexFragment;
                } else if (itemId == R.id.navigation_store) {
                    if (discoveryFragment == null) {
                        discoveryFragment = new DiscoveryFragment();
                    }
                    fragment = discoveryFragment;
                } else if (itemId == R.id.navigation_more) {
                    if (moreFragment == null) {
                        moreFragment = new MoreFragment();
                    }
                    fragment = moreFragment;
                }

                if (fragment != null) {
                    getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, fragment)
                            .commit();
                    return true;
                }
                return false;
            }
        });

        // Load default fragment
        if (savedInstanceState == null) {
            if (walletFragment == null) {
                walletFragment = new WalletFragment();
            }
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, walletFragment)
                    .commit();
        }
        
        // Register the receiver for language change
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(languageChangeReceiver, new IntentFilter(ACTION_UPDATE_LANGUAGE), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(languageChangeReceiver, new IntentFilter(ACTION_UPDATE_LANGUAGE));
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the current fragment to update wallet information
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (currentFragment instanceof WalletFragment) {
            // The WalletFragment should handle its own refresh in onResume
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(languageChangeReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver was not registered
        }
    }

    public WalletManager getWalletManager() {
        return walletManager;
    }

}