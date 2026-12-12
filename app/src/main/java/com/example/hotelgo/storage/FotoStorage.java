package com.example.hotelgo.storage;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.example.hotelgo.util.ReviewPhoto;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.StorageReference;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sube fotos de hoteles y habitaciones a Firebase Storage. La foto se reduce y se comprime antes de subir
 * (ReviewPhoto), se guarda con un nombre aleatorio y el resultado es una URL https descargable, que es lo que
 * se escribe en Firestore (en vez de la imagen incrustada o de una ruta que solo existe en el celular del admin).
 * Los callbacks siempre se ejecutan en el hilo principal.
 */
public final class FotoStorage {

    public interface Resultado {
        void ok(String url);

        void error(Exception e);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private FotoStorage() {
    }

    /** carpeta: por ejemplo "hoteles/3/fotos" o "hoteles/3/habitaciones/Hab. 101". */
    public static void subir(Context context, Uri uri, String carpeta, Resultado resultado) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            byte[] bytes;
            try {
                bytes = ReviewPhoto.toJpegBytes(app, uri);
            } catch (IOException | RuntimeException e) {
                MAIN.post(() -> resultado.error(e));
                return;
            }
            StorageReference ref = FirebaseStorage.getInstance().getReference()
                    .child(carpeta + "/" + UUID.randomUUID() + ".jpg");
            StorageMetadata meta = new StorageMetadata.Builder().setContentType("image/jpeg").build();
            ref.putBytes(bytes, meta)
                    .continueWithTask(tarea -> {
                        if (!tarea.isSuccessful()) throw tarea.getException();
                        return ref.getDownloadUrl();
                    })
                    .addOnSuccessListener(url -> resultado.ok(url.toString()))
                    .addOnFailureListener(resultado::error);
        });
    }
}
