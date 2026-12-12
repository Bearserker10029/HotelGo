package com.example.hotelgo.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Prepara la foto de una reseña: la reduce a 800 px y la comprime a JPEG hasta que pese menos de ~200 KB, y la
 * devuelve como imagen incrustada ("data:image/jpeg;base64,..."). Así cabe en el documento de Firestore (límite de
 * 1 MB) sin necesitar Firebase Storage, y ImageLoader ya sabe mostrarla.
 */
public final class ReviewPhoto {

    private static final int MAX_PX = 800;
    private static final int MAX_BYTES = 200 * 1024;

    private ReviewPhoto() {
    }

    /** Igual que {@link #toDataUri} pero devuelve los bytes JPEG, para subirlos a Firebase Storage. */
    public static byte[] toJpegBytes(Context context, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("No se pudo abrir la foto");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= MAX_PX && bounds.outHeight / (sample * 2) >= MAX_PX) sample *= 2;

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("No se pudo abrir la foto");
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) throw new IOException("La foto no es una imagen válida");

        int longest = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (longest > MAX_PX) {
            float scale = MAX_PX / (float) longest;
            bitmap = Bitmap.createScaledBitmap(bitmap, Math.round(bitmap.getWidth() * scale),
                    Math.round(bitmap.getHeight() * scale), true);
        }

        int quality = 80;
        byte[] bytes;
        do {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
            bytes = out.toByteArray();
            quality -= 10;
        } while (bytes.length > MAX_BYTES && quality >= 30);

        return bytes;
    }

    public static String toDataUri(Context context, Uri uri) throws IOException {
        return "data:image/jpeg;base64," + Base64.encodeToString(toJpegBytes(context, uri), Base64.NO_WRAP);
    }
}
