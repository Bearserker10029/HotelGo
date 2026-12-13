package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Hoteles favoritos del cliente. Copia local en SharedPreferences (ids como Set<String>) y en Firestore
 * mediante {@link PrefsSync}.
 */
public final class FavoritesRepository {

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
        upload(context);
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
        if (ids.remove(String.valueOf(hotelId))) {
            prefs(context).edit().putStringSet(KEY_HOTEL_IDS, ids).apply();
            upload(context);
        }
    }

    static void upload(Context context) {
        PrefsSync.save(PrefsSync.FAVORITES, getIds(context));
    }

    /** Lo que hay en la nube pasa a ser lo del celular. */
    static void sync(Context context, Object value) {
        if (!(value instanceof List)) {
            if (!getIds(context).isEmpty()) upload(context);
            return;
        }
        List<?> remote = (List<?>) value;
        Set<String> ids = new HashSet<>();
        for (Object id : remote) if (id instanceof Number) ids.add(String.valueOf(((Number) id).intValue()));
        prefs(context).edit().putStringSet(KEY_HOTEL_IDS, ids).apply();
    }

    /** El nombre de preferencia incluye el uid: antes era el mismo para cualquier cuenta de cliente. */
    private static SharedPreferences prefs(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = user != null ? user.getUid() : "anonimo";
        return context.getSharedPreferences("cliente_favoritos_" + uid, Context.MODE_PRIVATE);
    }
}
