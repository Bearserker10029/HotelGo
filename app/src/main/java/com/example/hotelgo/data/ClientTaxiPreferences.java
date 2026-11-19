package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * serverId y reservationCode del viaje de taxi activo del cliente (Sección 8): sin esto, cerrar la app
 * (o que el proceso muriera) hacía que el celular "olvidara" que había un viaje en curso, aunque el servidor
 * siguiera teniéndolo. Se guarda por uid, igual que el resto de los datos locales del cliente.
 */
public final class ClientTaxiPreferences {

    private static final String KEY_SERVER_ID = "server_id";
    private static final String KEY_RESERVATION_CODE = "reservation_code";

    private ClientTaxiPreferences() {
    }

    public static void save(Context context, long serverId, String reservationCode) {
        prefs(context).edit()
                .putLong(KEY_SERVER_ID, serverId)
                .putString(KEY_RESERVATION_CODE, reservationCode)
                .apply();
    }

    public static void clear(Context context) {
        prefs(context).edit().remove(KEY_SERVER_ID).remove(KEY_RESERVATION_CODE).apply();
    }

    /** null si no hay ningún viaje activo guardado en este celular. */
    public static Long getServerId(Context context) {
        SharedPreferences prefs = prefs(context);
        return prefs.contains(KEY_SERVER_ID) ? prefs.getLong(KEY_SERVER_ID, 0) : null;
    }

    public static String getReservationCode(Context context) {
        return prefs(context).getString(KEY_RESERVATION_CODE, null);
    }

    private static SharedPreferences prefs(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = user != null ? user.getUid() : "anonimo";
        return context.getApplicationContext().getSharedPreferences("cliente_taxi_activo_" + uid, Context.MODE_PRIVATE);
    }
}
