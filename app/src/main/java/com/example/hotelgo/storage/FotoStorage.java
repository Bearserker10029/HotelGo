package com.example.hotelgo.storage;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.example.hotelgo.BuildConfig;
import com.example.hotelgo.network.FirebaseTokenProvider;
import com.example.hotelgo.util.ReviewPhoto;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Sube fotos de hoteles y habitaciones a un bucket privado de S3 sin que la app tenga credenciales de AWS:
 * 1. La foto se reduce y se comprime a JPEG (ReviewPhoto).
 * 2. Se pide a la Lambda del API Gateway (POST /fotos/firmar), con el ID token de Firebase, una autorización de
 *    subida de 5 minutos. La Lambda comprueba que quien pide sea el administrador de ESE hotel (o superadmin) y
 *    limita la subida a JPEG de hasta 1 MB en la carpeta de ese hotel.
 * 3. La app sube el archivo directo a S3 con esa autorización.
 * El resultado es la URL de lectura (GET /fotos/ver/...), que redirige a una URL firmada de pocos segundos; esa
 * es la que se guarda en Firestore. Los callbacks siempre se ejecutan en el hilo principal.
 */
public final class FotoStorage {

    public interface Resultado {
        void ok(String url);

        void error(Exception e);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final MediaType JSON = MediaType.get("application/json");
    private static final MediaType JPEG = MediaType.get("image/jpeg");
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    private FotoStorage() {
    }

    /**
     * @param carpeta    "fotos" (galería del hotel) o "habitaciones"
     * @param habitacion número de la habitación; solo se usa con carpeta "habitaciones"
     */
    public static void subir(Context context, Uri uri, int hotelId, String carpeta, String habitacion,
                             Resultado resultado) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                String url = subirSincrono(app, uri, hotelId, carpeta, habitacion);
                MAIN.post(() -> resultado.ok(url));
            } catch (Exception e) {
                MAIN.post(() -> resultado.error(e));
            }
        });
    }

    private static String subirSincrono(Context app, Uri uri, int hotelId, String carpeta, String habitacion)
            throws IOException {
        byte[] bytes = ReviewPhoto.toJpegBytes(app, uri);

        JsonObject pedido = new JsonObject();
        pedido.addProperty("hotelId", hotelId);
        pedido.addProperty("carpeta", carpeta);
        if (habitacion != null) pedido.addProperty("habitacion", habitacion);

        JsonObject firma = pedirFirma(pedido.toString(), false);
        if (firma == null) firma = pedirFirma(pedido.toString(), true); // token vencido: se pide uno nuevo

        // S3 exige que los campos de la firma vayan antes del archivo
        MultipartBody.Builder formulario = new MultipartBody.Builder().setType(MultipartBody.FORM);
        for (Map.Entry<String, com.google.gson.JsonElement> campo : firma.getAsJsonObject("campos").entrySet()) {
            formulario.addFormDataPart(campo.getKey(), campo.getValue().getAsString());
        }
        formulario.addFormDataPart("file", "foto.jpg", RequestBody.create(bytes, JPEG));

        Request subida = new Request.Builder().url(firma.get("url").getAsString()).post(formulario.build()).build();
        try (Response r = HTTP.newCall(subida).execute()) {
            if (!r.isSuccessful()) throw new IOException("S3 rechazó la foto (" + r.code() + ")");
        }
        return firma.get("urlLectura").getAsString();
    }

    /** Devuelve la firma, o null si el servidor dijo 401 y todavía se puede reintentar con un token nuevo. */
    private static JsonObject pedirFirma(String cuerpo, boolean refrescar) throws IOException {
        String token = new FirebaseTokenProvider().obtener(refrescar);
        if (token == null) throw new IOException("No hay sesión de Firebase");
        String base = BuildConfig.TAXI_API_BASE_URL;
        if (!base.endsWith("/")) base += "/";
        Request pedido = new Request.Builder()
                .url(base + "fotos/firmar")
                .header("Authorization", "Bearer " + token)
                .post(RequestBody.create(cuerpo, JSON))
                .build();
        try (Response r = HTTP.newCall(pedido).execute()) {
            if (r.code() == 401 && !refrescar) return null;
            String texto = r.body() != null ? r.body().string() : "";
            if (!r.isSuccessful()) {
                throw new IOException("No se pudo firmar la subida (" + r.code() + "): " + texto);
            }
            return JsonParser.parseString(texto).getAsJsonObject();
        }
    }
}
