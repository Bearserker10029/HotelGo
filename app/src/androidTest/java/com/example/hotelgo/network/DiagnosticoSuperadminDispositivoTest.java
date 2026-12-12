package com.example.hotelgo.network;

import static org.junit.Assert.assertNotNull;

import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.hotelgo.BuildConfig;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Diagnóstico con la sesión de Firebase iniciada en el celular: pide a la API de la web GET /api/taxistas y a
 * Firestore (REST) el documento cuentas/{uid} con el mismo token, y escribe el resultado en el logcat (etiqueta
 * DIAG). Nunca escribe el token. Se corre con:
 *   adb shell am instrument -w -e class com.example.hotelgo.network.DiagnosticoSuperadminDispositivoTest
 *   com.example.hotelgo.test/androidx.test.runner.AndroidJUnitRunner
 */
@RunWith(AndroidJUnit4.class)
public class DiagnosticoSuperadminDispositivoTest {

    private static final String TAG = "DIAG";
    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build();

    @Test
    public void diagnostico() throws Exception {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        assertNotNull("Hay que iniciar sesión en la app", u);
        String token = new FirebaseTokenProvider().obtener(true); // token fresco
        assertNotNull(token);
        Log.i(TAG, "cuenta=" + u.getEmail() + " uid=" + u.getUid() + " emailVerificado=" + u.isEmailVerified());

        String base = BuildConfig.TAXI_API_BASE_URL.endsWith("/") ? BuildConfig.TAXI_API_BASE_URL : BuildConfig.TAXI_API_BASE_URL + "/";
        mostrar("API GET /api/taxistas", new Request.Builder().url(base + "api/taxistas")
                .header("Authorization", "Bearer " + token).build());
        mostrar("API GET /api/viajes", new Request.Builder().url(base + "api/viajes")
                .header("Authorization", "Bearer " + token).build());
        mostrar("Firestore cuentas/uid", new Request.Builder().url(
                "https://firestore.googleapis.com/v1/projects/hotelgo-89e15/databases/(default)/documents/cuentas/" + u.getUid())
                .header("Authorization", "Bearer " + token).build());
    }

    private void mostrar(String etiqueta, Request pedido) {
        try (Response r = http.newCall(pedido).execute()) {
            String cuerpo = r.body() != null ? r.body().string() : "";
            if (cuerpo.length() > 450) cuerpo = cuerpo.substring(0, 450) + "...";
            Log.i(TAG, etiqueta + " -> " + r.code() + " " + cuerpo.replace('\n', ' '));
        } catch (Exception e) {
            Log.i(TAG, etiqueta + " -> excepcion " + e);
        }
    }
}
