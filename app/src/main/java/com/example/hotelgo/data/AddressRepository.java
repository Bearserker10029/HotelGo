package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.storage.StorageHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class AddressRepository {
    private static final String FILE = "direcciones_cliente.json";
    private static final List<String> addresses = new ArrayList<>();
    private static Context appContext;
    private AddressRepository() {}
    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        String[] saved = StorageHelper.leerJsonInterno(appContext, FILE, String[].class);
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
        if (appContext != null) StorageHelper.guardarJsonInterno(appContext, FILE, addresses);
    }
}
