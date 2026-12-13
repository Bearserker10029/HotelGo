package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.storage.StorageHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class AddressRepository {
    private static final List<String> addresses = new ArrayList<>();
    private static Context appContext;
    private AddressRepository() {}

    /** El archivo incluye el uid: antes era el mismo para cualquier cuenta de cliente en este celular. */
    private static String archivo() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return "direcciones_cliente_" + (user != null ? user.getUid() : "anonimo") + ".json";
    }

    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        String[] saved = StorageHelper.leerJsonInterno(appContext, archivo(), String[].class);
        if (saved != null) addresses.addAll(Arrays.asList(saved));
    }
    public static synchronized List<String> getAll() { return new ArrayList<>(addresses); }
    public static synchronized void add(String address) {
        if (address == null || address.trim().isEmpty()) return;
        addresses.add(address.trim());
        persist();
    }
    public static synchronized void remove(String address) { addresses.remove(address); persist(); }
    private static void persist() {
        if (appContext != null) StorageHelper.guardarJsonInterno(appContext, archivo(), addresses);
        PrefsSync.save(PrefsSync.ADDRESSES, new ArrayList<>(addresses));
    }

    static synchronized void sync(Context context, Object value) {
        init(context);
        if (!(value instanceof List)) {
            if (!addresses.isEmpty()) persist();
            return;
        }
        addresses.clear();
        for (Object item : (List<?>) value) addresses.add(String.valueOf(item));
        StorageHelper.guardarJsonInterno(appContext, archivo(), addresses);
    }

    /** Al cerrar sesión o cambiar de cuenta: nada de esta cuenta debe seguir en memoria para la siguiente. */
    public static synchronized void reset() {
        addresses.clear();
        appContext = null;
    }
}
