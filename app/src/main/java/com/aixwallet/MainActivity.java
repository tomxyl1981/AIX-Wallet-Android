package com.aixwallet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.aixwallet.R;
import com.aixwallet.wallet.WalletManager;
import com.aixwallet.ui.wallet.WalletFragment;
import com.aixwallet.ui.wallet.create.CreateWalletFragment;
import com.aixwallet.ui.wallet.create.ImportWalletFragment;
import com.aixwallet.ui.dex.DexFragment;
import com.aixwallet.ui.discovery.DiscoveryFragment;
import com.aixwallet.ui.more.MoreFragment;

public class MainActivity extends AppCompatActivity {
    private WalletManager walletManager;
    private BottomNavigationView bottomNavigationView;
    private Toolbar toolbar;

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

        // Initialize toolbar
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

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
                String title = "";

                if (itemId == R.id.navigation_wallet) {
                    if (walletFragment == null) {
                        walletFragment = new WalletFragment();
                    }
                    fragment = walletFragment;
                    title = getString(R.string.title_wallet);
                } else if (itemId == R.id.navigation_dex) {
                    if (dexFragment == null) {
                        dexFragment = new DexFragment();
                    }
                    fragment = dexFragment;
                    title = getString(R.string.title_dex);
                } else if (itemId == R.id.navigation_store) {
                    if (discoveryFragment == null) {
                        discoveryFragment = new DiscoveryFragment();
                    }
                    fragment = discoveryFragment;
                    title = getString(R.string.title_store);
                } else if (itemId == R.id.navigation_more) {
                    if (moreFragment == null) {
                        moreFragment = new MoreFragment();
                    }
                    fragment = moreFragment;
                    title = getString(R.string.title_more_fragment);
                }

                if (fragment != null) {
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, fragment)
                            .commit();
                    setTitle(title);
                    return true;
                }
                return false;
            }
        });

        // Load default fragment
        if (savedInstanceState == null) {
            walletFragment = new WalletFragment();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, walletFragment)
                    .commit();
            setTitle(getString(R.string.title_wallet));
        }

        // Register broadcast receiver for language changes with proper flags for Android 14+
        IntentFilter filter = new IntentFilter(ACTION_UPDATE_LANGUAGE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // For Android 14+, specify RECEIVER_EXPORTED for app-internal broadcasts
            registerReceiver(languageChangeReceiver, filter, RECEIVER_EXPORTED);
        } else {
            // For older versions, use the traditional registration
            registerReceiver(languageChangeReceiver, filter);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(languageChangeReceiver);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_wallet_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_create_wallet) {
            navigateToFragment(new CreateWalletFragment());
            return true;
        } else if (itemId == R.id.action_import_wallet) {
            navigateToFragment(new ImportWalletFragment());
            return true;
        } else if (itemId == R.id.action_refresh) {
            refreshWallet();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void navigateToFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void refreshWallet() {
        if (walletFragment != null) {
            walletFragment.refreshWalletList();
        }
    }

    public WalletManager getWalletManager() {
        return walletManager;
    }

    public void setFragmentTitle(String title) {
        setTitle(title);
    }
}