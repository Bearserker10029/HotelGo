package com.example.hotelgo.client;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Única fuente de verdad de la búsqueda: la usan la pestaña Buscar, el asistente IA, el detalle del hotel y la
 * selección de habitación. Se guarda en el celular para no volver a pedir los datos al reabrir la app.
 */
public final class SearchCriteria {
    public static final int MAX_ADULTS = 20;
    public static final int MAX_CHILDREN = 10;
    public static final int MAX_PETS = 5;

    public static final int SORT_NONE = 0;
    public static final int SORT_PRICE_ASC = 1;
    public static final int SORT_PRICE_DESC = 2;
    public static final int SORT_BEST_RATED = 3;

    private static final String PREFS = "busqueda_cliente";

    private static LocalDate checkIn;
    private static LocalDate checkOut;
    private static int adults = 2;
    private static int children;
    private static int pets;
    private static int disabled;
    private static String location = "";
    private static String city;
    private static int sort = SORT_NONE;
    private static SharedPreferences prefs;
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private SearchCriteria() {}

    /** Restaura los criterios guardados; si pertenecían a otra cuenta, empieza de cero. */
    public static void init(Context context, String uid) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String owner = uid == null ? "" : uid;
        reset();
        if (owner.equals(prefs.getString("uid", ""))) {
            adults = clamp(prefs.getInt("adults", 2), 1, MAX_ADULTS);
            children = clamp(prefs.getInt("children", 0), 0, MAX_CHILDREN);
            pets = clamp(prefs.getInt("pets", 0), 0, MAX_PETS);
            disabled = clamp(prefs.getInt("disabled", 0), 0, MAX_DISABLED);
            location = prefs.getString("location", "");
            city = prefs.getString("city", null);
            sort = clamp(prefs.getInt("sort", SORT_NONE), SORT_NONE, SORT_BEST_RATED);
            long from = prefs.getLong("checkIn", 0);
            long to = prefs.getLong("checkOut", 0);
            // Unas fechas que ya pasaron no sirven para reservar
            if (to > from && from >= LocalDate.now().toEpochDay()) {
                checkIn = LocalDate.ofEpochDay(from);
                checkOut = LocalDate.ofEpochDay(to);
            }
        } else {
            prefs.edit().clear().putString("uid", owner).apply();
        }
        changed();
    }

    private static void reset() {
        checkIn = null;
        checkOut = null;
        adults = 2;
        children = 0;
        pets = 0;
        disabled = 0;
        location = "";
        city = null;
        sort = SORT_NONE;
    }

    public static LocalDate getCheckIn() { return checkIn; }
    public static LocalDate getCheckOut() { return checkOut; }
    public static int getAdults() { return adults; }
    public static int getChildren() { return children; }
    public static int getPets() { return pets; }
    public static String getLocation() { return location; }
    /** Ciudad elegida en el chip "Ciudad" o null. */
    public static String getCity() { return city; }
    public static int getSort() { return sort; }
    public static final int MAX_DISABLED = 5;
    /** Cuántos del grupo tienen una discapacidad: con alguno, solo hoteles accesibles y taxi adaptado. */
    public static int getDisabled() { return disabled; }
    public static boolean isAccessible() { return disabled > 0; }
    public static void setDisabled(int value) {
        int d = clamp(value, 0, MAX_DISABLED);
        if (d == disabled) return;
        disabled = d;
        changed();
    }
    public static int getTotalGuests() { return adults + children; }
    public static String guestsLabel() {
        String text = getTotalGuests() + (getTotalGuests() == 1 ? " huésped" : " huéspedes");
        if (pets > 0) text += " • " + pets + (pets == 1 ? " mascota" : " mascotas");
        return text;
    }
    public static String datesLabel() {
        return checkIn == null || checkOut == null ? "Elige tus fechas" : com.example.hotelgo.model.Reservation.formatRange(checkIn, checkOut);
    }
    public static void setDates(LocalDate from, LocalDate to) {
        if (from == null || to == null || !to.isAfter(from)) return;
        checkIn = from;
        checkOut = to;
        changed();
    }
    public static boolean hasDates() { return checkIn != null && checkOut != null; }
    public static void clearDates() {
        checkIn = null;
        checkOut = null;
        changed();
    }
    public static void setGuests(int adultCount, int childCount, int petCount) {
        int a = clamp(adultCount, 1, MAX_ADULTS);
        int c = clamp(childCount, 0, MAX_CHILDREN);
        int p = clamp(petCount, 0, MAX_PETS);
        if (a == adults && c == children && p == pets) return;
        adults = a;
        children = c;
        pets = p;
        changed();
    }
    public static void setLocation(String text) {
        String value = text == null ? "" : text;
        if (value.equals(location)) return;
        location = value;
        changed();
    }
    public static void setCity(String value) {
        if (Objects.equals(value, city)) return;
        city = value;
        changed();
    }
    public static void setSort(int value) {
        int s = clamp(value, SORT_NONE, SORT_BEST_RATED);
        if (s == sort) return;
        sort = s;
        changed();
    }
    /** Aplica de una sola vez lo que pidió el cliente al asistente (los demás criterios no cambian). */
    public static void apply(String newLocation, int adultCount, int childCount, int petCount, int newSort) {
        String value = newLocation == null ? "" : newLocation;
        // Una ubicación nueva reemplaza a la ciudad elegida antes con el chip
        if (!value.equals(location)) city = null;
        location = value;
        adults = clamp(adultCount, 1, MAX_ADULTS);
        children = clamp(childCount, 0, MAX_CHILDREN);
        pets = clamp(petCount, 0, MAX_PETS);
        sort = clamp(newSort, SORT_NONE, SORT_BEST_RATED);
        changed();
    }
    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    private static void changed() {
        save();
        for (Runnable listener : listeners) listener.run();
    }

    private static void save() {
        if (prefs == null) return;
        prefs.edit().putInt("adults", adults).putInt("children", children).putInt("pets", pets)
                .putInt("disabled", disabled)
                .putString("location", location).putString("city", city).putInt("sort", sort)
                .putLong("checkIn", checkIn == null ? 0 : checkIn.toEpochDay())
                .putLong("checkOut", checkOut == null ? 0 : checkOut.toEpochDay())
                .apply();
    }
}
