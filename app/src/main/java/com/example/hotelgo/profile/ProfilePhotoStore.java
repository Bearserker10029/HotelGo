package com.example.hotelgo.profile;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.hotelgo.ApplicationThreads;
import com.example.hotelgo.data.ProfileRepository;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Guarda la foto de perfil elegida en el Photo Picker. Las URIs del Photo Picker dejan de abrirse al reiniciar
 * la app, así que la imagen se copia al almacenamiento interno (reducida a 512 px y con la orientación EXIF
 * corregida). Todo el trabajo corre en el pool de hilos de la app, nunca en el hilo de UI.
 */
public final class ProfilePhotoStore {

    private static final String TAG = "ProfilePhotoStore";
    private static final int MAX_SIDE = 512;
    private static final int JPEG_QUALITY = 85;

    public interface Callback {
        /** Se llama en el hilo principal. */
        void onDone(boolean success);
    }

    private ProfilePhotoStore() {
    }

    public static void saveFromUri(Context context, String role, Uri uri, Callback callback) {
        Context app = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        ((ApplicationThreads) app).executorService.execute(() -> {
            boolean ok = write(app, role, uri);
            main.post(() -> callback.onDone(ok));
            // Copia en la nube: la foto también aparece si la persona cambia de celular (sin bloquear la pantalla)
            if (ok) {
                com.example.hotelgo.storage.FotoStorage.subirPerfil(app,
                        Uri.fromFile(ProfileRepository.photoFile(app, role)), role,
                        new com.example.hotelgo.storage.FotoStorage.Resultado() {
                            @Override public void ok(String url) { }

                            @Override public void error(Exception e) {
                                Log.w(TAG, "La foto de perfil no se subió a la nube; queda solo en este celular", e);
                            }
                        });
            }
        });
    }

    /** Vuelve a la imagen por defecto del rol. */
    public static void remove(Context context, String role) {
        File file = ProfileRepository.photoFile(context, role);
        if (file.exists() && !file.delete()) {
            Log.e(TAG, "No se pudo borrar " + file);
        }
        com.example.hotelgo.storage.FotoStorage.borrarPerfil(context, role);
    }

    private static boolean write(Context context, String role, Uri uri) {
        File target = ProfileRepository.photoFile(context, role);
        File temp = new File(target.getParentFile(), target.getName() + ".tmp");
        try {
            Bitmap bitmap = decodeScaled(context, uri);
            if (bitmap == null) return false;
            bitmap = rotateByExif(context, uri, bitmap);

            try (FileOutputStream out = new FileOutputStream(temp)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
            }
            // Se escribe en un temporal y luego se renombra: una foto a medias nunca reemplaza a la buena
            return temp.renameTo(target);
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Error al guardar la foto de perfil", e);
            return false;
        } finally {
            if (temp.exists() && !temp.delete()) {
                Log.w(TAG, "No se pudo borrar el temporal " + temp);
            }
        }
    }

    private static Bitmap decodeScaled(Context context, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        if (longest <= 0) return null;

        // Se decodifica ya reducida (potencia de 2) para no cargar la foto completa en memoria
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (longest / (options.inSampleSize * 2) >= MAX_SIDE) options.inSampleSize *= 2;

        Bitmap decoded;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            decoded = BitmapFactory.decodeStream(in, null, options);
        }
        if (decoded == null) return null;

        int side = Math.max(decoded.getWidth(), decoded.getHeight());
        if (side <= MAX_SIDE) return decoded;
        float scale = (float) MAX_SIDE / side;
        return Bitmap.createScaledBitmap(decoded, Math.round(decoded.getWidth() * scale),
                Math.round(decoded.getHeight() * scale), true);
    }

    private static Bitmap rotateByExif(Context context, Uri uri, Bitmap bitmap) {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return bitmap;
            int orientation = new ExifInterface(in)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int degrees;
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90: degrees = 90; break;
                case ExifInterface.ORIENTATION_ROTATE_180: degrees = 180; break;
                case ExifInterface.ORIENTATION_ROTATE_270: degrees = 270; break;
                default: return bitmap;
            }
            Matrix matrix = new Matrix();
            matrix.postRotate(degrees);
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        } catch (IOException e) {
            Log.w(TAG, "No se pudo leer la orientación EXIF; se usa la foto tal cual", e);
            return bitmap;
        }
    }
}
