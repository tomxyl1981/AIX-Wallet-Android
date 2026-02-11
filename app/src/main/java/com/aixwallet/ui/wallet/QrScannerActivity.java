package com.aixwallet.ui.wallet;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

public class QrScannerActivity extends AppCompatActivity {

    private static final String TAG = "QrScannerActivity";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startQrScan();
    }

    private void startQrScan() {
        try {
            IntentIntegrator integrator = new IntentIntegrator(this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
            integrator.setPrompt("Scan AIX address QR code");
            integrator.setCameraId(0);
            integrator.setBeepEnabled(true);
            integrator.setOrientationLocked(false);
            integrator.initiateScan();
        } catch (Exception e) {
            Log.e(TAG, "Failed to start QR scan", e);
            Toast.makeText(this, "QR scanner not available", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            String scannedText = result.getContents();
            Log.d(TAG, "Scanned: " + scannedText);

            String address = parseAddressFromQr(scannedText);
            Toast.makeText(this, "Scanned: " + address, Toast.LENGTH_SHORT).show();

            Intent resultIntent = new Intent();
            resultIntent.putExtra("address", address);
            setResult(RESULT_OK, resultIntent);
            finish();
        } else {
            Toast.makeText(this, "Scan cancelled", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private String parseAddressFromQr(String qrText) {
        if (qrText == null) return "";

        qrText = qrText.trim();

        if (qrText.startsWith("aix:")) {
            qrText = qrText.substring(4).trim();
        } else if (qrText.startsWith("skycoin:")) {
            qrText = qrText.substring(8).trim();
        }

        int questionMark = qrText.indexOf('?');
        if (questionMark > 0) {
            qrText = qrText.substring(0, questionMark);
        }

        return qrText.trim();
    }
}
