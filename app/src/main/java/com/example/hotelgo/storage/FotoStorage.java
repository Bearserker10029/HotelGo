package com.example.hotelgo.storage;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.example.hotelgo.BuildConfig;
import com.example.hotelgo.network.FirebaseTokenProvider;
import com.example.hotelgo.util.ReviewPhoto;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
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
 * Sube fotos a un bucket privado de S3 sin que la app tenga credenciales de AWS:
 * 1. La foto se reduce y se comprime a JPEG (ReviewPhoto).
 * 2. Se pide a la Lambda del API Gateway (POST /fotos/firmar), con el ID token de Firebase, una autorización de
 *    subida de 5 minutos. La Lambda decide según el tipo de foto: fotos y habitaciones solo las sube el admin de
 *    ESE hotel (o el superadmin); la foto de una reseña, el cliente dueño de la reserva; la foto de perfil, la
 *    propia cuenta (el uid sale del token, nunca del pedido). Además limita la subida a JPEG de hasta 1 MB.
 * 3. La app sube el archivo directo a S3 con esa autorización.
 * Se lee con GET /fotos/ver/... (redirige a una URL firmada de pocos segundos). Los callbacks se ejecutan en
 * el hilo principal.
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
     * Foto de hotel o de habitación.
     * @param carpeta    "fotos" (galería del hotel) o "habitaciones"
     * @param habitacion número de la habitación; solo se usa con carpeta "habitaciones"
     */
    public static void subir(Context context, Uri uri, int hotelId, String carpeta, String habitacion,
                             Resultado resultado) {
        JsonObject pedido = new JsonObject();
        pedido.addProperty("hotelId", hotelId);
        pedido.addProperty("carpeta", carpeta);
        if (habitacion != null) pedido.addProperty("habitacion", habitacion);
        ejecutar(context, uri, pedido, resultado);
    }

    /** Foto de perfil de la cuenta actual para ese rol ("cliente", "admin", "superadmin" o "taxista"). */
    public static void subirPerfil(Context context, Uri uri, String rol, Resultado resultado) {
        JsonObject pedido = new JsonObject();
        pedido.addProperty("carpeta", "perfil");
        pedido.addProperty("rol", rol);
        ejecutar(context, uri, pedido, resultado);
    }

    /** Foto de la reseña de una estadía; solo la puede subir el cliente dueño de esa reserva. */
    public static void subirResena(Context context, Uri uri, int hotelId, String codigoReserva, Resultado resultado) {
        JsonObject pedido = new JsonObject();
        pedido.addProperty("carpeta", "resenas");
        pedido.addProperty("hotelId", hotelId);
        pedido.addProperty("codigo", codigoReserva);
        ejecutar(context, uri, pedido, resultado);
    }

    private static void ejecutar(Context context, Uri uri, JsonObject pedido, Resultado resultado) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                String url = subirSincrono(app, uri, pedido);
                if (resultado != null) MAIN.post(() -> resultado.ok(url));
            } catch (Exception e) {
                if (resultado != null) MAIN.post(() -> resultado.error(e));
            }
        });
    }

    /** La persona quitó su foto de perfil: se elimina también la copia de la nube (si falla, no pasa nada). */
    public static void borrarPerfil(Context context, String rol) {
        JsonObject pedido = new JsonObject();
        pedido.addProperty("carpeta", "perfil");
        pedido.addProperty("rol", rol);
        pedido.addProperty("borrar", true);
        EXECUTOR.execute(() -> {
            try {
                if (pedirFirma(pedido.toString(), false) == null) pedirFirma(pedido.toString(), true);
            } catch (Exception ignorada) {
                // sin conexión: la copia de la nube queda, y solo aparecería de nuevo en otro celular
            }
        });
    }

    // ───────── Foto de perfil: descarga para otros dispositivos ─────────

    public interface Descarga {
        /** En el hilo principal. */
        void listo(boolean hayFoto);
    }

    /**
     * Baja la foto de perfil de la cuenta actual (si existe en S3) y la guarda en destino. Sirve cuando la persona
     * cambió de celular o reinstaló la app: la foto sigue en la nube pero no en este teléfono.
     */
    public static void descargarPerfil(Context context, String rol, File destino, Descarga descarga) {
        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) return;
        String uid = usuario.getUid();
        EXECUTOR.execute(() -> {
            boolean ok = false;
            try {
                ok = descargarSincrono(urlPerfil(uid, rol), destino);
            } catch (Exception ignorada) {
                // sin conexión o sin foto en la nube: se queda la imagen por defecto
            }
            boolean resultado = ok;
            MAIN.post(() -> descarga.listo(resultado));
        });
    }

    /** Baja la foto de perfil de OTRA cuenta (el superadmin la ve en la lista de usuarios). La lectura es pública por la API. */
    public static void descargarPerfilDe(String uid, String rol, File destino, Descarga descarga) {
        EXECUTOR.execute(() -> {
            boolean ok = false;
            try {
                ok = descargarSincrono(urlPerfil(uid, rol), destino);
            } catch (Exception ignorada) {
                // sin foto en la nube o sin conexión: queda el ícono por defecto
            }
            boolean resultado = ok;
            MAIN.post(() -> descarga.listo(resultado));
        });
    }

    /** URL de lectura de la foto de perfil de ese uid y rol (puede no existir en S3 todavía). */
    public static String urlPerfil(String uid, String rol) {
        return baseApi() + "fotos/ver/perfiles/" + uid + "/" + rol + ".jpg";
    }

    private static boolean descargarSincrono(String url, File destino) throws IOException {
        Request pedido = new Request.Builder().url(url).get().build();
        try (Response r = HTTP.newCall(pedido).execute()) {
            if (!r.isSuccessful() || r.body() == null) return false;
            File temporal = new File(destino.getParentFile(), destino.getName() + ".descarga");
            try (InputStream in = r.body().byteStream(); FileOutputStream out = new FileOutputStream(temporal)) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            }
            // se renombra al final: una descarga a medias nunca reemplaza a una foto buena
            boolean movida = temporal.renameTo(destino);
            if (!movida) temporal.delete();
            return movida;
        }
    }

    // ───────── Subida ─────────

    private static String baseApi() {
        String base = BuildConfig.TAXI_API_BASE_URL;
        return base.endsWith("/") ? base : base + "/";
    }

    private static String subirSincrono(Context app, Uri uri, JsonObject pedido) throws IOException {
        byte[] bytes = ReviewPhoto.toJpegBytes(app, uri);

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
        Request pedido = new Request.Builder()
                .url(baseApi() + "fotos/firmar")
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
