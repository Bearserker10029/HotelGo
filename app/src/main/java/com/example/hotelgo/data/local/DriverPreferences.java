package com.example.hotelgo.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.hotelgo.network.dto.FirebaseLoginResponse;
import com.example.hotelgo.network.dto.TaxistaDto;
import com.example.hotelgo.network.dto.ViajeDto;
import com.google.gson.Gson;

/** Preferencias del taxista guardadas como clave-valor en SharedPreferences. */
public final class DriverPreferences {

    private static final String FILE = "driver_prefs";
    private static final Gson GSON = new Gson();

    public static final String KEY_ONLINE = "online";
    public static final String KEY_PUSH = "push_enabled";
    public static final String KEY_PROMO = "promo_enabled";
    public static final String KEY_DARK = "dark_mode";
    public static final String KEY_DATA_SAVER = "data_saver";
    /** true después del primer pedido de permiso: distingue "bloqueado" de "cerró el diálogo". */
    public static final String KEY_NOTIF_ASKED = "notif_asked";

    // Sesión y perfil del taxista obtenidos de POST /api/auth/firebase
    public static final String KEY_TAXISTA_ID = "taxista_id";
    public static final String KEY_DRIVER_ESTADO = "driver_estado";
    public static final String KEY_PROFILE_JSON = "profile_json";

    private DriverPreferences() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static void saveDriverSession(Context context, FirebaseLoginResponse response) {
        if (response == null) return;
        SharedPreferences.Editor editor = prefs(context).edit();
        if (response.taxistaId != null) {
            editor.putLong(KEY_TAXISTA_ID, response.taxistaId);
        } else if (response.perfil != null && response.perfil.id != null) {
            editor.putLong(KEY_TAXISTA_ID, response.perfil.id);
        }
        if (response.estado != null) {
            editor.putString(KEY_DRIVER_ESTADO, response.estado);
        }
        TaxistaDto perfil = response.perfil;
        if (perfil == null) {
            perfil = new TaxistaDto();
            perfil.id = response.taxistaId;
            perfil.nombres = response.nombres;
            perfil.apellidos = response.apellidos;
            perfil.correoElectronico = response.correo;
            perfil.estado = response.estado;
            perfil.habilitado = response.habilitado;
        }
        editor.putString(KEY_PROFILE_JSON, GSON.toJson(perfil));
        editor.apply();
    }

    public static long getTaxistaId(Context context) {
        return prefs(context).getLong(KEY_TAXISTA_ID, -1L);
    }

    public static TaxistaDto getDriverProfile(Context context) {
        String json = prefs(context).getString(KEY_PROFILE_JSON, null);
        if (json == null || json.isEmpty()) return null;
        try {
            return GSON.fromJson(json, TaxistaDto.class);
        } catch (Exception e) {
            return null;
        }
    }

    public static void clearDriverSession(Context context) {
        prefs(context).edit()
                .remove(KEY_TAXISTA_ID)
                .remove(KEY_DRIVER_ESTADO)
                .remove(KEY_PROFILE_JSON)
                .apply();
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
    public static final String KEY_TRIP_ID = "trip_id";
    public static final String KEY_TRIP_CODE = "trip_code";
    public static final String KEY_TRIP_GUEST = "trip_guest";
    public static final String KEY_TRIP_ORIGIN = "trip_origin";
    public static final String KEY_TRIP_DESTINATION = "trip_destination";
    public static final String KEY_TRIP_STATE = "trip_state";
    public static final String KEY_TRIP_ON_BOARD = "trip_on_board";
    public static final String KEY_TRIP_ORIGIN_LAT = "trip_origin_lat";
    public static final String KEY_TRIP_ORIGIN_LNG = "trip_origin_lng";
    public static final String KEY_TRIP_DEST_LAT = "trip_dest_lat";
    public static final String KEY_TRIP_DEST_LNG = "trip_dest_lng";
    public static final String KEY_TRIP_SCHEDULE = "trip_schedule";
    public static final String KEY_TRIP_GUEST_PHOTO = "trip_guest_photo";
    public static final String KEY_TRIP_PASSENGERS = "trip_passengers";
    public static final String KEY_TRIP_CHILDREN = "trip_children";
    public static final String KEY_TRIP_PETS = "trip_pets";
    public static final String KEY_TRIP_ACCESSIBLE = "trip_accessible";

    public static void saveActiveTrip(Context context, ViajeDto dto) {
        if (dto == null) return;
        String code = dto.codigoReserva != null && !dto.codigoReserva.isEmpty()
                ? dto.codigoReserva
                : (dto.id != null ? "TX-" + dto.id : "");
        String estado = dto.estado != null ? dto.estado : "ASIGNADO";
        // Llegada: se recoge en el aeropuerto y se deja en el hotel
        boolean ida = "AEROPUERTO_HOTEL".equals(dto.sentido);
        String hotel = dto.hotelNombre != null ? dto.hotelNombre : "Hotel";
        String aeropuerto = dto.aeropuerto != null ? dto.aeropuerto : "Aeropuerto";
        Double recojoLat = ida ? dto.destinoLatitud : dto.origenLatitud;
        Double recojoLng = ida ? dto.destinoLongitud : dto.origenLongitud;
        Double dejadaLat = ida ? dto.origenLatitud : dto.destinoLatitud;
        Double dejadaLng = ida ? dto.origenLongitud : dto.destinoLongitud;
        SharedPreferences.Editor editor = prefs(context).edit()
                .putLong(KEY_TRIP_ID, dto.id != null ? dto.id : -1L)
                .putString(KEY_TRIP_CODE, code)
                .putString(KEY_TRIP_GUEST, dto.pasajero != null ? dto.pasajero : "Huésped")
                .putString(KEY_TRIP_ORIGIN, ida ? aeropuerto : hotel)
                .putString(KEY_TRIP_DESTINATION, ida ? hotel : aeropuerto)
                .putString(KEY_TRIP_STATE, estado)
                .putBoolean(KEY_TRIP_ON_BOARD, "EN_TRASLADO".equals(estado));
        if (recojoLat != null && recojoLng != null) {
            editor.putString(KEY_TRIP_ORIGIN_LAT, String.valueOf(recojoLat));
            editor.putString(KEY_TRIP_ORIGIN_LNG, String.valueOf(recojoLng));
        }
        if (dejadaLat != null && dejadaLng != null) {
            editor.putString(KEY_TRIP_DEST_LAT, String.valueOf(dejadaLat));
            editor.putString(KEY_TRIP_DEST_LNG, String.valueOf(dejadaLng));
        }
        editor.putString(KEY_TRIP_SCHEDULE, dto.fechaHoraProgramada != null ? dto.fechaHoraProgramada : "")
                .putString(KEY_TRIP_GUEST_PHOTO, dto.pasajeroFotoUrl != null ? dto.pasajeroFotoUrl : "")
                .putInt(KEY_TRIP_PASSENGERS, dto.cantidadPasajeros != null ? dto.cantidadPasajeros : 1)
                .putInt(KEY_TRIP_CHILDREN, dto.cantidadNinos != null ? dto.cantidadNinos : 0)
                .putInt(KEY_TRIP_PETS, dto.cantidadMascotas != null ? dto.cantidadMascotas : 0)
                .putBoolean(KEY_TRIP_ACCESSIBLE, Boolean.TRUE.equals(dto.requiereAccesible));
        editor.apply();
    }

    public static void saveActiveTrip(Context context, String code, String guest, String origin, String destination) {
        prefs(context).edit()
                .putString(KEY_TRIP_CODE, code)
                .putString(KEY_TRIP_GUEST, guest)
                .putString(KEY_TRIP_ORIGIN, origin)
                .putString(KEY_TRIP_DESTINATION, destination)
                .putString(KEY_TRIP_STATE, "ASIGNADO")
                .putBoolean(KEY_TRIP_ON_BOARD, false)
                .apply();
    }

    public static void saveActiveTripState(Context context, String estado) {
        prefs(context).edit()
                .putString(KEY_TRIP_STATE, estado)
                .putBoolean(KEY_TRIP_ON_BOARD, "EN_TRASLADO".equals(estado))
                .apply();
    }

    public static long getActiveTripId(Context context) {
        return prefs(context).getLong(KEY_TRIP_ID, -1L);
    }

    public static String getActiveTripState(Context context) {
        return prefs(context).getString(KEY_TRIP_STATE, "ASIGNADO");
    }

    public static boolean hasActiveTrip(Context context) {
        return prefs(context).getLong(KEY_TRIP_ID, -1L) > 0 || prefs(context).contains(KEY_TRIP_CODE);
    }

    public static String getTripValue(Context context, String key) {
        return prefs(context).getString(key, "");
    }

    public static void clearActiveTrip(Context context) {
        prefs(context).edit()
                .remove(KEY_TRIP_ID)
                .remove(KEY_TRIP_CODE)
                .remove(KEY_TRIP_GUEST)
                .remove(KEY_TRIP_ORIGIN)
                .remove(KEY_TRIP_DESTINATION)
                .remove(KEY_TRIP_STATE)
                .remove(KEY_TRIP_ON_BOARD)
                .remove(KEY_TRIP_ORIGIN_LAT)
                .remove(KEY_TRIP_ORIGIN_LNG)
                .remove(KEY_TRIP_DEST_LAT)
                .remove(KEY_TRIP_DEST_LNG)
                .remove(KEY_TRIP_SCHEDULE)
                .remove(KEY_TRIP_GUEST_PHOTO)
                .remove(KEY_TRIP_PASSENGERS)
                .remove(KEY_TRIP_CHILDREN)
                .remove(KEY_TRIP_PETS)
                .apply();
    }
}
