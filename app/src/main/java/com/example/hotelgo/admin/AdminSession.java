package com.example.hotelgo.admin;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Sesión local del administrador de hotel (SharedPreferences). Guarda el rol
 * activo, el hotel administrado, los últimos filtros usados en Cuartos y
 * Reservas (estado + rango de fechas) y un contador de aperturas.
 * Todas las escrituras usan apply() (asíncrono).
 */
public final class AdminSession {

    private static final String PREFS = "admin_session_prefs";
    private static final String KEY_ROLE = "role";
    private static final String KEY_HOTEL_NAME = "hotel_name";
    private static final String KEY_HOTEL_ID = "hotel_id";
    private static final String KEY_LAST_ROOMS_FILTER = "last_rooms_filter";
    private static final String KEY_OPEN_COUNT = "app_open_count";
    private static final String KEY_BOOKINGS_ESTADO = "bookings_estado";
    private static final String KEY_BOOKINGS_FECHA_INI = "bookings_fecha_ini";
    private static final String KEY_BOOKINGS_FECHA_FIN = "bookings_fecha_fin";

    public static final String ROLE_ADMIN_HOTEL = "admin_hotel";
    private static final String DEFAULT_FILTER = "all";

    private AdminSession() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void saveSession(Context context, String hotelName, int hotelId) {
        prefs(context).edit()
                .putString(KEY_ROLE, ROLE_ADMIN_HOTEL)
                .putString(KEY_HOTEL_NAME, hotelName)
                .putInt(KEY_HOTEL_ID, hotelId)
                .apply();
    }

    public static String getRole(Context context) {
        return prefs(context).getString(KEY_ROLE, ROLE_ADMIN_HOTEL);
    }

    public static String getHotelName(Context context, String fallbackName) {
        return prefs(context).getString(KEY_HOTEL_NAME, fallbackName);
    }

    public static int getHotelId(Context context, int fallbackId) {
        return prefs(context).getInt(KEY_HOTEL_ID, fallbackId);
    }

    public static void setLastRoomsFilter(Context context, String estado) {
        prefs(context).edit().putString(KEY_LAST_ROOMS_FILTER, estado).apply();
    }

    public static String getLastRoomsFilter(Context context) {
        return prefs(context).getString(KEY_LAST_ROOMS_FILTER, DEFAULT_FILTER);
    }
    public static void saveBookingsEstado(Context context, String estado) {
        prefs(context).edit().putString(KEY_BOOKINGS_ESTADO, estado).apply();
    }

    public static String getBookingsEstado(Context context) {
        return prefs(context).getString(KEY_BOOKINGS_ESTADO, DEFAULT_FILTER);
    }
    public static void saveBookingsRangoFechas(Context context, String fechaIni, String fechaFin) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (fechaIni == null || fechaFin == null) {
            editor.remove(KEY_BOOKINGS_FECHA_INI)
                    .remove(KEY_BOOKINGS_FECHA_FIN);
        } else {
            editor.putString(KEY_BOOKINGS_FECHA_INI, fechaIni)
                    .putString(KEY_BOOKINGS_FECHA_FIN, fechaFin);
        }
        editor.apply();
    }
    public static String getBookingsFechaIni(Context context) {
        return prefs(context).getString(KEY_BOOKINGS_FECHA_INI, null);
    }
    public static String getBookingsFechaFin(Context context) {
        return prefs(context).getString(KEY_BOOKINGS_FECHA_FIN, null);
    }
    public static int incrementAndGetOpenCount(Context context) {
        SharedPreferences p = prefs(context);
        int count = p.getInt(KEY_OPEN_COUNT, 0) + 1;
        p.edit().putInt(KEY_OPEN_COUNT, count).apply();
        return count;
    }

    public static int getOpenCount(Context context) {
        return prefs(context).getInt(KEY_OPEN_COUNT, 0);
    }

    private static final String KEY_ASSIGNED_HOTEL = "hotel_asignado";
    private static final String KEY_ASSIGNED_HOTEL_ID = "hotel_asignado_id";

    /** Hotel que el superadmin asignó a este admin (usuarios/{id}.hotelAsignado), para abrir sin red. */
    public static void saveAssignedHotelName(Context context, String hotelName) {
        prefs(context).edit().putString(KEY_ASSIGNED_HOTEL, hotelName).apply();
    }

    public static String getAssignedHotelName(Context context) {
        return prefs(context).getString(KEY_ASSIGNED_HOTEL, null);
    }

    /** Id estable del hotel asignado (usuarios/{id}.hotelAsignadoId), para abrir sin red. */
    public static void saveAssignedHotelId(Context context, int hotelId) {
        prefs(context).edit().putInt(KEY_ASSIGNED_HOTEL_ID, hotelId).apply();
    }

    public static int getAssignedHotelId(Context context, int fallback) {
        return prefs(context).getInt(KEY_ASSIGNED_HOTEL_ID, fallback);
    }
}
