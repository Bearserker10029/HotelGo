package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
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

    /** Ids de los hoteles favoritos, en el orden en que se guardaron no se garantiza: se devuelven ordenados. */
    public static List<Integer> getIds(Context context) {
        List<Integer> ids = new ArrayList<>();
        for (String id : prefs(context).getStringSet(KEY_HOTEL_IDS, new HashSet<>())) {
            try {
                ids.add(Integer.parseInt(id));
            } catch (NumberFormatException ignored) {
                // un valor corrupto no debe tumbar la lista
            }
        }
        Collections.sort(ids);
        return ids;
    }

    public static void remove(Context context, int hotelId) {
        Set<String> ids = new HashSet<>(prefs(context).getStringSet(KEY_HOTEL_IDS, new HashSet<>()));
        if (ids.remove(String.valueOf(hotelId))) prefs(context).edit().putStringSet(KEY_HOTEL_IDS, ids).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
