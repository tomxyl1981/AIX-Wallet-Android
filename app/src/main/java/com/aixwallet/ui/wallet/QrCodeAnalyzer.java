package com.aixwallet.ui.wallet;

import android.graphics.ImageFormat;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import java.nio.ByteBuffer;

public class QrCodeAnalyzer implements ImageAnalysis.Analyzer {

    private final OnQrCodeFoundListener listener;

    public interface OnQrCodeFoundListener {
        void onQrCodeFound(String qrCodeText);
    }

    public QrCodeAnalyzer(OnQrCodeFoundListener listener) {
        this.listener = listener;
    }

    @Override
    public void analyze(ImageProxy image) {
        if (image.getFormat() != ImageFormat.YUV_420_888) {
            image.close();
            return;
        }

        ByteBuffer buffer = image.getPlanes()[0].getBuffer();
        byte[] data = new byte[buffer.remaining()];
        buffer.get(data);

        // 使用 ZXing 解析 QR 码
        try {
            com.google.zxing.BinaryBitmap bitmap = new com.google.zxing.BinaryBitmap(
                    new com.google.zxing.common.HybridBinarizer(
                            new com.google.zxing.PlanarYUVLuminanceSource(
                                    data,
                                    image.getWidth(),
                                    image.getHeight(),
                                    0,
                                    0,
                                    image.getWidth(),
                                    image.getHeight(),
                                    false
                            )
                    )
            );

            com.google.zxing.Result result = new com.google.zxing.MultiFormatReader().decode(bitmap, null);

            if (result != null && listener != null) {
                listener.onQrCodeFound(result.getText());
            }
        } catch (com.google.zxing.NotFoundException e) {
            // 未找到 QR 码，继续扫描
        } catch (Exception e) {
            e.printStackTrace();
        }

        image.close();
    }
}
