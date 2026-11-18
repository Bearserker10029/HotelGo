package com.example.hotelgo.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Carga la foto de un taxista desde lo que guarda la web: una URL https o una imagen incrustada ("data:image/...;base64").
 * Si falla, deja el recurso de reemplazo. Sin librerías externas: el caché es un LruCache en memoria (1/8 de la
 * memoria máxima de la app), así las fotos no se vuelven a descargar cada vez que se entra a una pantalla.
 */
public final class ImageLoader {

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** Caché en memoria: la clave es tamaño + fuente, porque la misma foto se pide a 400 y a 1024 px. */
    private static final android.util.LruCache<String, Bitmap> CACHE =
            new android.util.LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
                @Override protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount() / 1024;
                }
            };
    private static final int MAX_PX = 400;
    public static final int MAX_PX_GRANDE = 1024; // fotos de cabecera (detalle del hotel)

    private ImageLoader() {
    }

    public static void load(ImageView view, @Nullable String source, @DrawableRes int placeholder) {
        load(view, source, placeholder, MAX_PX);
    }

    /**
     * Muestra la foto de un hotel o habitación: pone al instante el degradado y, si hay URL, la descarga y la
     * reemplaza. Si no hay URL o falla (sin internet, 403...) se queda el degradado.
     */
    public static void show(ImageView view, @Nullable String url, int maxPx) {
        int fallback = com.example.hotelgo.R.drawable.bg_photo_rounded_sm;
        if (url == null || url.isEmpty()) {
            view.setTag(null); // cancela una descarga pendiente de otra foto si la vista se reutiliza
            view.setImageResource(fallback);
            return;
        }
        load(view, url, fallback, maxPx);
    }

    public static void show(ImageView view, @Nullable String url) {
        show(view, url, MAX_PX);
    }

    public static void load(ImageView view, @Nullable String source, @DrawableRes int placeholder, int maxPx) {
        if (source == null || source.isEmpty()) {
            view.setTag(null);
            view.setImageResource(placeholder);
            return;
        }
        String key = maxPx + "|" + source;
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setTag(source);
            view.setImageBitmap(cached);
            return;
        }
        view.setImageResource(placeholder);
        view.setTag(source);
        EXECUTOR.execute(() -> {
            Bitmap bitmap = decode(source, maxPx);
            if (bitmap == null) return;
            CACHE.put(key, bitmap);
            MAIN.post(() -> {
                // La vista pudo reutilizarse para otra imagen mientras descargaba
                if (source.equals(view.getTag())) view.setImageBitmap(bitmap);
            });
        });
    }

    @Nullable
    private static Bitmap decode(String source, int maxPx) {
        try {
            if (source.startsWith("data:")) {
                int coma = source.indexOf(',');
                if (coma < 0) return null;
                byte[] bytes = Base64.decode(source.substring(coma + 1), Base64.DEFAULT);
                return reducir(bytes, maxPx);
            }
            if (source.startsWith("https://")) {
                HttpURLConnection con = (HttpURLConnection) new URL(source).openConnection();
                con.setConnectTimeout(8000);
                con.setReadTimeout(8000);
                try (InputStream in = con.getInputStream()) {
                    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    return reducir(out.toByteArray(), maxPx);
                } finally {
                    con.disconnect();
                }
            }
        } catch (Exception e) {
            // se conserva el reemplazo
        }
        return null;
    }

    /** Decodifica reduciendo el tamaño para no gastar memoria con fotos de varios megapixeles. */
    @Nullable
    private static Bitmap reducir(byte[] bytes, int maxPx) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        int muestra = 1;
        while (opts.outWidth / (muestra * 2) >= maxPx && opts.outHeight / (muestra * 2) >= maxPx) muestra *= 2;
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = muestra;
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
    }
}