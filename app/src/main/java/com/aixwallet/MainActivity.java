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
import androidx.fragment.app.FragmentManager;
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

    private WalletFragment walletFragment;
    private DexFragment dexFragment;
    private DiscoveryFragment discoveryFragment;
    private MoreFragment moreFragment;

    private int currentNavItemId = R.id.navigation_wallet;

    private static final String ACTION_UPDATE_LANGUAGE = "com.aixwallet.UPDATE_LANGUAGE";

    private BroadcastReceiver languageChangeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_UPDATE_LANGUAGE.equals(intent.getAction())) {
                recreate();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        walletManager = new WalletManager(this);

        bottomNavigationView = findViewById(R.id.navigation_wallet);
        
        bottomNavigationView.setOnItemSelectedListener(item -> {
            currentNavItemId = item.getItemId();
            Fragment fragment = null;
            String title = "";
            int menuResId = 0;

            if (item.getItemId() == R.id.navigation_wallet) {
                if (walletFragment == null) {
                    walletFragment = new WalletFragment();
                }
                fragment = walletFragment;
                title = getString(R.string.title_wallet);
                menuResId = R.menu.menu_wallet_main;
            } else if (item.getItemId() == R.id.navigation_dex) {
                if (dexFragment == null) {
                    dexFragment = new DexFragment();
                }
                fragment = dexFragment;
                title = getString(R.string.title_dex);
            } else if (item.getItemId() == R.id.navigation_store) {
                if (discoveryFragment == null) {
                    discoveryFragment = new DiscoveryFragment();
                }
                fragment = discoveryFragment;
                title = getString(R.string.title_store);
            } else if (item.getItemId() == R.id.navigation_more) {
                if (moreFragment == null) {
                    moreFragment = new MoreFragment();
                }
                fragment = moreFragment;
                title = getString(R.string.title_more_fragment);
            }

            if (fragment != null) {
                clearBackStack();
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .commit();
                setTitle(title);
                invalidateOptionsMenu();
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            walletFragment = new WalletFragment();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, walletFragment)
                    .commit();
            setTitle(getString(R.string.title_wallet));
        }

        IntentFilter filter = new IntentFilter(ACTION_UPDATE_LANGUAGE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(languageChangeReceiver, filter, RECEIVER_EXPORTED);
        } else {
            registerReceiver(languageChangeReceiver, filter);
        }
    }

    private void clearBackStack() {
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(languageChangeReceiver);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (currentNavItemId == R.id.navigation_wallet) {
            getMenuInflater().inflate(R.menu.menu_wallet_main, menu);
        }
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