package com.aixwallet.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.aixwallet.R;

public class ThemeSettingsActivity extends AppCompatActivity {
    private RadioButton rbLight, rbDark, rbAuto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_theme);

        rbLight = findViewById(R.id.rb_light);
        rbDark = findViewById(R.id.rb_dark);
        rbAuto = findViewById(R.id.rb_auto);

        rbLight.setOnClickListener(v -> saveTheme("light"));
        rbDark.setOnClickListener(v -> saveTheme("dark"));
        rbAuto.setOnClickListener(v -> saveTheme("auto"));
    }

    private void saveTheme(String theme) {
        android.content.SharedPreferences prefs = getSharedPreferences("AIXWallet", MODE_PRIVATE);
        prefs.edit().putString("theme", theme).apply();
        Toast.makeText(this, "Theme saved", Toast.LENGTH_SHORT).show();
        finish();
    }
}
