package com.aixwallet.ui.wallet;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import com.aixwallet.wallet.Wallet;
import com.aixwallet.wallet.WalletManager;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.QRCodeWriter;
import java.util.Hashtable;

public class ReceiveAixFragment extends Fragment {

    private static final String TAG = "ReceiveAixFragment";
    private ImageView ivQrCode;
    private TextView tvAddress;
    private WalletManager walletManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_receive_aix, container, false);

        initViews(view);
        loadWalletAddress();

        return view;
    }

    private void initViews(View view) {
        ivQrCode = view.findViewById(R.id.iv_qr_code);
        tvAddress = view.findViewById(R.id.tv_address);
        walletManager = new WalletManager(requireContext());
    }

    private void loadWalletAddress() {
        Wallet wallet = walletManager.getCurrentWallet();
        if (wallet != null) {
            String address = wallet.getAddress();
            tvAddress.setText(address);
            generateQrCode(address);
        } else {
            tvAddress.setText("No wallet found");
        }
    }

    private void generateQrCode(String content) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            Hashtable<EncodeHintType, String> hints = new Hashtable<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

            com.google.zxing.common.BitMatrix bitMatrix = qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, 256, 256, hints);

            int width = bitMatrix.getWidth();
            int height = bitMatrix.getHeight();
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);

            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bitmap.setPixel(x, y, bitMatrix.get(x, y) ? android.graphics.Color.BLACK : android.graphics.Color.WHITE);
                }
            }

            ivQrCode.setImageBitmap(bitmap);
        } catch (WriterException e) {
            Log.e(TAG, "QR Code generation failed", e);
        }
    }

    public static ReceiveAixFragment newInstance() {
        return new ReceiveAixFragment();
    }
}
