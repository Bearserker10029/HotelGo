package com.example.hotelgo.util;

import android.content.Context;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.util.function.Consumer;

/** Escáner de QR en vivo de Google Play Services: lee apenas se apunta y no pide permiso de cámara. */
public final class QrScanner {

    private QrScanner() {
    }

    /** onText se llama en el hilo principal; cancelar el escáner no llama a nada. */
    public static void scan(@NonNull Context context, @NonNull Consumer<String> onText) {
        Context app = context.getApplicationContext();
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build();
        GmsBarcodeScanning.getClient(context, options).startScan()
                .addOnSuccessListener(barcode -> {
                    String text = barcode.getRawValue();
                    if (text != null) onText.accept(text.trim());
                })
                .addOnFailureListener(e -> Toast.makeText(app,
                        "No se pudo abrir el escáner. Ingresa el código a mano.", Toast.LENGTH_LONG).show());
    }
}
