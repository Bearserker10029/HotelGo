package com.example.hotelgo.push;

import android.content.Context;
import android.util.Log;

import com.example.hotelgo.ApplicationThreads;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.TaxiApi;
import com.example.hotelgo.network.dto.DispositivoRequest;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.messaging.FirebaseMessaging;

import java.io.IOException;
import java.util.concurrent.Executor;

import retrofit2.Response;

/**
 * Asocia el token FCM de este celular a la cuenta con sesion iniciada (POST /api/dispositivos) y lo quita
 * al cerrar sesion. Solo para huespedes y taxistas: son los roles que reciben avisos de viajes.
 * Los fallos de red no molestan al usuario: se reintenta en el proximo ingreso.
 */
public final class PushRegistrar {

    private static final String TAG = "PushRegistrar";

    private PushRegistrar() {
    }

    /** Pide el token actual a FCM y lo registra (si hay sesion). Llamar al entrar a la pantalla de un rol. */
    public static void registrar(Context context) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                registrar(context, task.getResult());
            } else {
                Log.w(TAG, "No se pudo obtener el token de FCM", task.getException());
            }
        });
    }

    /** Registra un token ya conocido (p. ej. el que entrega onNewToken). */
    public static void registrar(Context context, String token) {
        if (token == null || token.isEmpty()) return;
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return; // se registrara al iniciar sesion
        Context app = context.getApplicationContext();
        ejecutor(app).execute(() -> registrarSync(ApiClient.taxiApi(), token));
    }

    /** Quita este celular de la cuenta antes de cerrar sesion (necesita el token de Firebase aun vigente). */
    public static void quitar(Context context, Runnable alTerminar) {
        Context app = context.getApplicationContext();
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                alTerminar.run();
                return;
            }
            String token = task.getResult();
            ejecutor(app).execute(() -> {
                try {
                    quitarSync(ApiClient.taxiApi(), token);
                } finally {
                    alTerminar.run();
                }
            });
        });
    }

    // Visibles para pruebas (sin Firebase ni Android)

    static boolean registrarSync(TaxiApi api, String token) {
        try {
            Response<Void> r = api.registrarDispositivo(new DispositivoRequest(token)).execute();
            if (!r.isSuccessful()) Log.w(TAG, "El servidor rechazo el registro del dispositivo: HTTP " + r.code());
            return r.isSuccessful();
        } catch (IOException e) {
            Log.w(TAG, "Sin red para registrar el dispositivo: " + e.getMessage());
            return false;
        }
    }

    static boolean quitarSync(TaxiApi api, String token) {
        try {
            return api.eliminarDispositivo(token).execute().isSuccessful();
        } catch (IOException e) {
            Log.w(TAG, "Sin red para quitar el dispositivo: " + e.getMessage());
            return false;
        }
    }

    private static Executor ejecutor(Context app) {
        if (app instanceof ApplicationThreads) return ((ApplicationThreads) app).executorService;
        return Runnable::run;
    }
}
