package com.aixwallet.ui.settings;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.widget.RadioButton;
import androidx.appcompat.app.AppCompatActivity;
import com.aixwallet.AIXWalletApplication;
import com.aixwallet.R;
import java.util.Locale;

public class LanguageSettingsActivity extends AppCompatActivity {

    private RadioButton rbEnglish, rbChinese;
    private static final String PREF_LANGUAGE = "selected_language";
    private static final String DEFAULT_LANGUAGE = "en";
    private static final String ACTION_UPDATE_LANGUAGE = "com.aixwallet.UPDATE_LANGUAGE";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Apply the selected language before setting content view
        loadLocale();
        setContentView(R.layout.activity_settings_language);

        initViews();
        setSelectedLanguage();
        
        rbEnglish.setOnClickListener(v -> changeLanguage("en"));
        rbChinese.setOnClickListener(v -> changeLanguage("zh"));
    }

    private void initViews() {
        rbEnglish = findViewById(R.id.rb_english);
        rbChinese = findViewById(R.id.rb_chinese);
    }

    private void setSelectedLanguage() {
        String lang = getSelectedLanguage();
        if ("zh".equals(lang)) {
            rbChinese.setChecked(true);
        } else {
            rbEnglish.setChecked(true);
        }
    }

    private void changeLanguage(String languageCode) {
        // Update the language in the application
        AIXWalletApplication.getInstance().setLanguage(languageCode);
        
        // Update the locale in this activity too
        updateActivityLocale(languageCode);
        
        // Send broadcast to update all activities
        Intent intent = new Intent(ACTION_UPDATE_LANGUAGE);
        sendBroadcast(intent);
        
        // Return to the previous activity
        finish();
    }
    
    private void updateActivityLocale(String languageCode) {
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);
        
        Resources resources = getResources();
        Configuration config = resources.getConfiguration();
        config.setLocale(locale);
        resources.updateConfiguration(config, resources.getDisplayMetrics());
    }

    private String getSelectedLanguage() {
        SharedPreferences sharedPreferences = getSharedPreferences("LanguagePrefs", Context.MODE_PRIVATE);
        return sharedPreferences.getString(PREF_LANGUAGE, DEFAULT_LANGUAGE);
    }

    private void setLocale(String languageCode) {
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);
        
        Resources resources = getResources();
        Configuration config = resources.getConfiguration();
        config.setLocale(locale);
        resources.updateConfiguration(config, resources.getDisplayMetrics());
    }

    private void loadLocale() {
        String language = getSelectedLanguage();
        setLocale(language);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // No need to unregister receiver as it's been removed.
    }
}