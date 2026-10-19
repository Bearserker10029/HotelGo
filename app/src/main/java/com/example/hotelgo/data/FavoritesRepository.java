package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/**
 * Hoteles favoritos del cliente (SharedPreferences, Lab 5). Guarda los ids como Set<String>.
 * TODO(Lab6-Firebase): pasar a la base de datos del usuario.
 */
public final class FavoritesRepository {

    private static final String PREFS = "cliente_favoritos";
    private static final String KEY_HOTEL_IDS = "hotel_ids";

    private FavoritesRepository() {
    }

    public static boolean isFavorite(Context context, int hotelId) {
        return prefs(context).getStringSet(KEY_HOTEL_IDS, new HashSet<>())
                .contains(String.valueOf(hotelId));
    }

    /** Agrega o quita el hotel y devuelve el nuevo estado (true = quedó en favoritos). */
    public static boolean toggle(Context context, int hotelId) {
        // El Set que devuelve getStringSet no se debe modificar: se trabaja sobre una copia
        Set<String> ids = new HashSet<>(prefs(context).getStringSet(KEY_HOTEL_IDS, new HashSet<>()));
        String id = String.valueOf(hotelId);
        boolean added = ids.add(id);
        if (!added) ids.remove(id);
        prefs(context).edit().putStringSet(KEY_HOTEL_IDS, ids).apply();
        return added;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
