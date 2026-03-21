package com.aixwallet;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import java.util.Locale;

public class AIXWalletApplication extends Application {
    private static AIXWalletApplication instance;
    
    private static final String PREF_LANGUAGE = "selected_language";
    private static final String DEFAULT_LANGUAGE = "en";

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        
        // Apply the selected language on app startup
        updateLanguage();
        
        // Anti-debug: Kill process if running in debug mode (disabled for development)
        // if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
        //     android.os.Process.killProcess(android.os.Process.myPid());
        //     System.exit(1);
        // }
    }

    public static AIXWalletApplication getInstance() {
        return instance;
    }
    
    public void updateLanguage() {
        String language = getSelectedLanguage();
        if (language != null && !language.isEmpty()) {
            updateConfigurationForLanguage(this, language);
        }
    }
    
    private String getSelectedLanguage() {
        SharedPreferences prefs = getSharedPreferences("LanguagePrefs", Context.MODE_PRIVATE);
        return prefs.getString(PREF_LANGUAGE, DEFAULT_LANGUAGE);
    }
    
    public void setLanguage(String languageCode) {
        SharedPreferences prefs = getSharedPreferences("LanguagePrefs", Context.MODE_PRIVATE);
        prefs.edit().putString(PREF_LANGUAGE, languageCode).apply();
        
        updateConfigurationForLanguage(this, languageCode);
    }
    
    private void updateConfigurationForLanguage(Context context, String languageCode) {
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);
        
        Resources resources = context.getResources();
        Configuration config = resources.getConfiguration();
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(locale);
            config.setLocales(new LocaleList(locale));
        } else {
            config.locale = locale;
        }
        
        resources.updateConfiguration(config, resources.getDisplayMetrics());
    }
    
    public Locale getCurrentLocale() {
        SharedPreferences prefs = getSharedPreferences("LanguagePrefs", Context.MODE_PRIVATE);
        String languageCode = prefs.getString(PREF_LANGUAGE, DEFAULT_LANGUAGE);
        return new Locale(languageCode);
    }
}