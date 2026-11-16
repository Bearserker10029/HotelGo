package com.example.hotelgo.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;
import android.widget.ImageView;

import com.example.hotelgo.ApplicationThreads;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.model.DriverAccount;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repositorio y cliente HTTP REST del perfil del taxista.
 *
 * Endpoints consumidos:
 * - POST /api/auth/login       (obtiene el JWT Bearer token)
 * - GET  /api/taxistas/me      (perfil del taxista autenticado)
 * - GET  /api/taxistas/{id}    (perfil por ID)
 * - PUT  /api/taxistas/me      (actualizar perfil)
 */
public final class DriverAccountRepository {

    private static final String TAG = "DriverAccountRepo";

    /**
     * URL Base de la API:
     * - Emulador Android (localhost de la PC): "http://10.0.2.2:8080/api/"
     * - Celular físico en la misma red local:  "http://<IP_LOCAL_PC>:8080/api/"
     */
    public static final String BASE_URL_EMULATOR = "http://10.0.2.2:8080/api/";
    public static String BASE_URL = BASE_URL_EMULATOR;

    // Credenciales por defecto del taxista para autenticar cuando aún no hay sesión guardada
    public static final String DEFAULT_EMAIL = "usuario8@example.com";
    public static final String DEFAULT_PASSWORD = "Taxista123!";

    private static final int TIMEOUT_MS = 8000;
    private static final Gson GSON = new Gson();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final ExecutorService FALLBACK_EXECUTOR = Executors.newCachedThreadPool();

    private static final LruCache<String, Bitmap> IMAGE_CACHE = new LruCache<>(16);

    private DriverAccountRepository() {}

    public interface Callback {
        void onSuccess(DriverAccount account);
        default void onError(String message) {}
    }

    public interface LoginCallback {
        void onSuccess(LoginResponse response);
        default void onError(String message) {}
    }

    /** Request JSON para POST /api/auth/login */
    public static class LoginRequest {
        @SerializedName("correo")
        public final String correo;

        @SerializedName("password")
        public final String password;

        public LoginRequest(String correo, String password) {
            this.correo = correo;
            this.password = password;
        }
    }

    /** Respuesta JSON de POST /api/auth/login */
    public static class LoginResponse {
        @SerializedName("message")
        public String message;

        @SerializedName("token")
        public String token;

        @SerializedName("tokenType")
        public String tokenType;

        @SerializedName("expiresIn")
        public Long expiresIn;

        @SerializedName("usuarioId")
        public Long usuarioId;

        @SerializedName("rol")
        public String rol;

        @SerializedName("nombres")
        public String nombres;

        @SerializedName("apellidos")
        public String apellidos;

        @SerializedName("correo")
        public String correo;

        @SerializedName("taxistaId")
        public Long taxistaId;

        @SerializedName("redirect")
        public String redirect;
    }

    /**
     * Devuelve de inmediato el último perfil guardado en caché (o los datos por defecto si aún no se descargó),
     * para poblar la vista sin parpadeos mientras termina la petición a la API REST.
     */
    public static DriverAccount getCached(Context context) {
        if (context != null) {
            String json = DriverPreferences.getProfileJson(context);
            if (json != null && !json.isEmpty()) {
                try {
                    DriverAccount cached = GSON.fromJson(json, DriverAccount.class);
                    if (cached != null) return cached;
                } catch (Exception ignored) {
                }
            }
        }
        return defaultAccount();
    }

    /** Compatibilidad síncrona cuando no se dispone de Context. */
    public static DriverAccount get() {
        return defaultAccount();
    }

    /**
     * Inicia sesión contra POST /api/auth/login y guarda el JWT Bearer token y taxistaId en SharedPreferences.
     */
    public static void login(Context context, String correo, String password, LoginCallback callback) {
        Context appCtx = context.getApplicationContext();
        executor(appCtx).execute(() -> {
            try {
                LoginResponse res = loginSync(appCtx, correo, password);
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onSuccess(res);
                });
            } catch (Exception e) {
                Log.w(TAG, "Error en login API REST: " + e.getMessage());
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
            }
        });
    }

    /**
     * Obtiene el perfil del taxista autenticado desde GET /api/taxistas/me enviando Authorization: Bearer <token>.
     * Si no hay token guardado o si expira (401/403), realiza login automático y reintenta.
     */
    public static void fetchMyProfile(Context context, Callback callback) {
        Context appCtx = context.getApplicationContext();
        executor(appCtx).execute(() -> {
            try {
                String token = DriverPreferences.getAuthToken(appCtx);
                if (token == null || token.isEmpty()) {
                    LoginResponse loginRes = loginSync(appCtx, DEFAULT_EMAIL, DEFAULT_PASSWORD);
                    token = loginRes.token;
                }

                DriverAccount account;
                try {
                    account = getProfileSync(appCtx, "taxistas/me", token);
                } catch (HttpStatusException statusEx) {
                    if (statusEx.code == 401 || statusEx.code == 403) {
                        // Token expirado o inválido: renovar sesión y reintentar
                        LoginResponse loginRes = loginSync(appCtx, DEFAULT_EMAIL, DEFAULT_PASSWORD);
                        token = loginRes.token;
                        account = getProfileSync(appCtx, "taxistas/me", token);
                    } else {
                        long taxistaId = DriverPreferences.getTaxistaId(appCtx);
                        if (taxistaId > 0) {
                            account = getProfileSync(appCtx, "taxistas/" + taxistaId, token);
                        } else {
                            throw statusEx;
                        }
                    }
                }

                DriverAccount finalAccount = account;
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onSuccess(finalAccount);
                });
            } catch (Exception e) {
                Log.w(TAG, "No se pudo conectar a la API REST (" + e.getMessage() + "), usando caché/respaldo.");
                DriverAccount fallback = getCached(appCtx);
                MAIN_HANDLER.post(() -> {
                    if (callback != null) {
                        callback.onSuccess(fallback);
                        callback.onError(e.getMessage());
                    }
                });
            }
        });
    }

    /**
     * Obtiene el perfil de un taxista por ID: GET /api/taxistas/{id}
     */
    public static void fetchProfileById(Context context, long id, Callback callback) {
        Context appCtx = context.getApplicationContext();
        executor(appCtx).execute(() -> {
            try {
                String token = DriverPreferences.getAuthToken(appCtx);
                if (token == null || token.isEmpty()) {
                    token = loginSync(appCtx, DEFAULT_EMAIL, DEFAULT_PASSWORD).token;
                }
                DriverAccount account = getProfileSync(appCtx, "taxistas/" + id, token);
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onSuccess(account);
                });
            } catch (Exception e) {
                Log.w(TAG, "Error en GET /api/taxistas/" + id + ": " + e.getMessage());
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
            }
        });
    }

    /**
     * Actualiza el perfil del taxista autenticado: PUT /api/taxistas/me
     */
    public static void updateMyProfile(Context context, DriverAccount updated, Callback callback) {
        Context appCtx = context.getApplicationContext();
        executor(appCtx).execute(() -> {
            try {
                String token = DriverPreferences.getAuthToken(appCtx);
                if (token == null || token.isEmpty()) {
                    token = loginSync(appCtx, DEFAULT_EMAIL, DEFAULT_PASSWORD).token;
                }
                String bodyJson = GSON.toJson(updated);
                String responseJson = requestSync("PUT", BASE_URL + "taxistas/me", token, bodyJson);
                DriverAccount saved = GSON.fromJson(responseJson, DriverAccount.class);
                if (saved != null) {
                    DriverPreferences.saveProfileJson(appCtx, responseJson);
                }
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onSuccess(saved != null ? saved : updated);
                });
            } catch (Exception e) {
                Log.w(TAG, "Error en PUT /api/taxistas/me: " + e.getMessage());
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
            }
        });
    }

    /**
     * Descarga y muestra de forma asíncrona una imagen remota (fotoUrl o fotoAutoUrl) en un ImageView.
     */
    public static void loadImage(ImageView imageView, String rawUrl) {
        if (imageView == null || rawUrl == null || rawUrl.trim().isEmpty()) return;
        String resolvedUrl = resolveImageUrl(rawUrl.trim());
        imageView.setTag(resolvedUrl);

        Bitmap cached = IMAGE_CACHE.get(resolvedUrl);
        if (cached != null) {
            applyBitmap(imageView, cached);
            return;
        }

        Context appCtx = imageView.getContext().getApplicationContext();
        executor(appCtx).execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(resolvedUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(TIMEOUT_MS);
                conn.setReadTimeout(TIMEOUT_MS);
                conn.setInstanceFollowRedirects(true);
                String token = DriverPreferences.getAuthToken(appCtx);
                if (token != null && !token.isEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    try (InputStream is = conn.getInputStream()) {
                        Bitmap bmp = BitmapFactory.decodeStream(is);
                        if (bmp != null) {
                            IMAGE_CACHE.put(resolvedUrl, bmp);
                            MAIN_HANDLER.post(() -> {
                                if (resolvedUrl.equals(imageView.getTag())) {
                                    applyBitmap(imageView, bmp);
                                }
                            });
                        }
                    }
                }
            } catch (Exception e) {
                Log.d(TAG, "No se pudo cargar imagen (" + resolvedUrl + "): " + e.getMessage());
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void applyBitmap(ImageView imageView, Bitmap bitmap) {
        imageView.setImageTintList(null);
        imageView.setPadding(0, 0, 0, 0);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setClipToOutline(true);
        imageView.setImageBitmap(bitmap);
    }

    /**
     * Si el backend devuelve una ruta relativa (ej. "/fotos/carlos.jpg") o con "localhost:8080",
     * la adapta al host configurado en BASE_URL para que cargue en el emulador/dispositivo.
     */
    private static String resolveImageUrl(String url) {
        String hostRoot = BASE_URL.endsWith("/api/")
                ? BASE_URL.substring(0, BASE_URL.length() - 5)
                : BASE_URL;
        if (url.startsWith("/")) {
            return hostRoot + url;
        }
        if (url.startsWith("http://localhost:8080")) {
            return hostRoot + url.substring("http://localhost:8080".length());
        }
        if (url.startsWith("http://127.0.0.1:8080")) {
            return hostRoot + url.substring("http://127.0.0.1:8080".length());
        }
        return url;
    }

    private static LoginResponse loginSync(Context appCtx, String correo, String password) throws IOException {
        String reqJson = GSON.toJson(new LoginRequest(correo, password));
        String resJson = requestSync("POST", BASE_URL + "auth/login", null, reqJson);
        LoginResponse res = GSON.fromJson(resJson, LoginResponse.class);
        if (res == null || res.token == null || res.token.isEmpty()) {
            throw new IOException("Respuesta de login sin token JWT");
        }
        long taxistaId = res.taxistaId != null ? res.taxistaId : -1L;
        DriverPreferences.saveAuthSession(appCtx, res.token, taxistaId);
        return res;
    }

    private static DriverAccount getProfileSync(Context appCtx, String path, String token) throws IOException {
        String resJson = requestSync("GET", BASE_URL + path, token, null);
        DriverAccount account = GSON.fromJson(resJson, DriverAccount.class);
        if (account == null) {
            throw new IOException("JSON de perfil vacío");
        }
        DriverPreferences.saveProfileJson(appCtx, resJson);
        return account;
    }

    private static String requestSync(String method, String fullUrl, String bearerToken, String jsonBody)
            throws IOException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(fullUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");

            if (bearerToken != null && !bearerToken.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + bearerToken);
            }

            if (jsonBody != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                }
            }

            int code = conn.getResponseCode();
            InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String response = readStream(stream);

            if (code < 200 || code >= 300) {
                throw new HttpStatusException(code, "HTTP " + code + ": " + response);
            }
            return response;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readStream(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static ExecutorService executor(Context appCtx) {
        if (appCtx instanceof ApplicationThreads) {
            return ((ApplicationThreads) appCtx).executorService;
        }
        return FALLBACK_EXECUTOR;
    }

    private static DriverAccount defaultAccount() {
        return new DriverAccount(
                1L,
                "Carlos",
                "Quispe Mamani",
                "DNI",
                "72845190",
                "1990-05-12",
                "usuario8@example.com",
                "+51987654321",
                "Av. Los Álamos 123, Cusco",
                "https://example.com/fotos/carlos.jpg",
                "V2C-452",
                "https://example.com/fotos/auto1.jpg",
                "HABILITADO",
                "2026-09-14T23:30:00",
                4.5
        );
    }

    private static class HttpStatusException extends IOException {
        final int code;

        HttpStatusException(int code, String message) {
            super(message);
            this.code = code;
        }
    }
}
