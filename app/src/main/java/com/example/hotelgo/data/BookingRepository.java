package com.example.hotelgo.data;

import androidx.annotation.Nullable;
import com.example.hotelgo.model.Booking;
import java.util.ArrayList;
import java.util.List;

/** Reservas del administrador; se sincronizan desde la fuente remota, sin datos de demostración. */
public final class BookingRepository {
    public static final String PENDING = "pending";
    public static final String CONFIRMED = "confirmed";
    public static final String CANCELLED = "cancelled";
    private static final List<Booking> bookings = new ArrayList<>();
    private BookingRepository() {}
    public static synchronized List<Booking> getAll() { return new ArrayList<>(bookings); }
    @Nullable public static synchronized Booking findById(int id) {
        for (Booking b : bookings) if (b.getId() == id) return b;
        return null;
    }
    public static synchronized List<Booking> getActive() {
        List<Booking> result = new ArrayList<>();
        for (Booking b : bookings) if (CONFIRMED.equals(b.getEstado())) result.add(b);
        return result;
    }
    public static synchronized void setStatus(int id, String status) {
        Booking booking = findById(id);
        if (booking != null) booking.setEstado(status);
    }
}
