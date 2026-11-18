package com.example.hotelgo.util;

import android.graphics.Bitmap;
import android.graphics.Color;

import androidx.annotation.Nullable;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.Locale;

/**
 * QR de check-in: el cliente lo muestra en recepción y el hotel lo escanea (mismo mecanismo que el QR del taxi). El
 * contenido es "HGCI:" + código de la reserva, así no se confunde con el QR "TX-..." del taxi.
 */
public final class CheckinQr {

    public static final String PREFIX = "HGCI:";

    private CheckinQr() {
    }

    public static String encode(String reservationCode) {
        return PREFIX + reservationCode;
    }

    /** Código de reserva dentro de lo escaneado o escrito a mano ("HGCI:HG-ABC123" o "HG-ABC123"); null si no lo es. */
    @Nullable
    public static String parse(@Nullable String text) {
        if (text == null) return null;
        String clean = text.trim().toUpperCase(Locale.ROOT);
        if (clean.startsWith(PREFIX)) clean = clean.substring(PREFIX.length());
        return clean.startsWith("HG-") && clean.length() >= 5 ? clean : null;
    }

    @Nullable
    public static Bitmap bitmap(String content, int sizePx) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx);
            int width = matrix.getWidth();
            int height = matrix.getHeight();
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) pixels[y * width + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            }
            return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
        } catch (WriterException e) {
            return null;
        }
    }

    /** Lee el QR de una foto; null si no se detecta ninguno. */
    @Nullable
    public static String decode(Bitmap bitmap) {
        try {
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            int[] pixels = new int[width * height];
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
            RGBLuminanceSource source = new RGBLuminanceSource(width, height, pixels);
            Result result = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(source)));
            return result != null ? result.getText() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
