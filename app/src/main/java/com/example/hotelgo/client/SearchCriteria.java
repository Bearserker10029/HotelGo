package com.example.hotelgo.client;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Criterios compartidos entre las pestañas de búsqueda y la selección de habitación. */
public final class SearchCriteria {
    private static LocalDate checkIn;
    private static LocalDate checkOut;
    private static int adults = 2;
    private static int children;
    private static int pets;
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private SearchCriteria() {}
    public static LocalDate getCheckIn() { return checkIn; }
    public static LocalDate getCheckOut() { return checkOut; }
    public static int getAdults() { return adults; }
    public static int getChildren() { return children; }
    public static int getPets() { return pets; }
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
        adults = Math.max(1, Math.min(20, adultCount));
        children = Math.max(0, Math.min(20, childCount));
        pets = Math.max(0, Math.min(10, petCount));
        changed();
    }
    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }
    private static void changed() { for (Runnable listener : listeners) listener.run(); }
}
