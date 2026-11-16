package com.example.hotelgo.data.local;

import android.content.Context;
import android.content.SharedPreferences;

/** Preferencias del taxista guardadas como clave-valor en SharedPreferences. */
public final class DriverPreferences {

    private static final String FILE = "driver_prefs";

    public static final String KEY_ONLINE = "online";
    public static final String KEY_PUSH = "push_enabled";
    public static final String KEY_PROMO = "promo_enabled";
    public static final String KEY_DARK = "dark_mode";
    public static final String KEY_DATA_SAVER = "data_saver";
    /** true después del primer pedido de permiso: distingue "bloqueado" de "cerró el diálogo". */
    public static final String KEY_NOTIF_ASKED = "notif_asked";

    // Sesión JWT y caché del perfil obtenido de la API REST
    public static final String KEY_AUTH_TOKEN = "auth_token";
    public static final String KEY_TAXISTA_ID = "taxista_id";
    public static final String KEY_PROFILE_JSON = "profile_json";

    private DriverPreferences() {}

    public static void saveAuthSession(Context context, String token, long taxistaId) {
        prefs(context).edit()
                .putString(KEY_AUTH_TOKEN, token)
                .putLong(KEY_TAXISTA_ID, taxistaId)
                .apply();
    }

    public static String getAuthToken(Context context) {
        return prefs(context).getString(KEY_AUTH_TOKEN, null);
    }

    public static long getTaxistaId(Context context) {
        return prefs(context).getLong(KEY_TAXISTA_ID, -1L);
    }

    public static void saveProfileJson(Context context, String json) {
        prefs(context).edit().putString(KEY_PROFILE_JSON, json).apply();
    }

    public static String getProfileJson(Context context) {
        return prefs(context).getString(KEY_PROFILE_JSON, null);
    }

    public static void clearAuthSession(Context context) {
        prefs(context).edit()
                .remove(KEY_AUTH_TOKEN)
                .remove(KEY_TAXISTA_ID)
                .remove(KEY_PROFILE_JSON)
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean get(Context context, String key, boolean defaultValue) {
        return prefs(context).getBoolean(key, defaultValue);
    }

    public static void set(Context context, String key, boolean value) {
        prefs(context).edit().putBoolean(key, value).apply();
    }

    public static boolean isOnline(Context context) {
        return get(context, KEY_ONLINE, false);
    }

    public static boolean isPushEnabled(Context context) {
        return get(context, KEY_PUSH, true);
    }

    // Viaje en curso: permite recuperarlo al volver a la pestaña o reabrir la app
    public static final String KEY_TRIP_CODE = "trip_code";
    public static final String KEY_TRIP_GUEST = "trip_guest";
    public static final String KEY_TRIP_ORIGIN = "trip_origin";
    public static final String KEY_TRIP_DESTINATION = "trip_destination";
    public static final String KEY_TRIP_ON_BOARD = "trip_on_board";

    public static void saveActiveTrip(Context context, String code, String guest, String origin, String destination) {
        prefs(context).edit()
                .putString(KEY_TRIP_CODE, code)
                .putString(KEY_TRIP_GUEST, guest)
                .putString(KEY_TRIP_ORIGIN, origin)
                .putString(KEY_TRIP_DESTINATION, destination)
                .putBoolean(KEY_TRIP_ON_BOARD, false)
                .apply();
    }

    public static boolean hasActiveTrip(Context context) {
        return prefs(context).contains(KEY_TRIP_CODE);
    }

    public static String getTripValue(Context context, String key) {
        return prefs(context).getString(key, "");
    }

    public static void clearActiveTrip(Context context) {
        prefs(context).edit()
                .remove(KEY_TRIP_CODE)
                .remove(KEY_TRIP_GUEST)
                .remove(KEY_TRIP_ORIGIN)
                .remove(KEY_TRIP_DESTINATION)
                .remove(KEY_TRIP_ON_BOARD)
                .apply();
    }
}
