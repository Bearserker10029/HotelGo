package com.example.hotelgo.data;

import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.Reservation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Reservas del hotel vistas por el administrador (Kuntur Wasi Boutique).
 * La #1 es la misma estadía que ve el cliente de la app (mismo código), así el chat
 * y el checkout quedan conectados entre ambos roles.
 *
 * Cada reserva guarda dos versiones de sus fechas:
 *  - formatShort(...)  → texto corto para mostrar en la UI ("15 oct")
 *  - LocalDate.toString() → ISO "yyyy-MM-dd" para filtrar por rango de fechas
 */
public class BookingRepository {

    public static final String PENDING = "pending";
    public static final String CONFIRMED = "confirmed";
    public static final String CANCELLED = "cancelled";

    private static final List<Booking> bookings = new ArrayList<>();

    static {
        Reservation appClient = ReservationRepository.findById(1);
        LocalDate t = LocalDate.now();

        bookings.add(new Booking(1, "Harold Cueva", "Doble Superior",
                Reservation.formatShort(appClient.getCheckInDate()),
                Reservation.formatShort(appClient.getCheckOutDate()),
                appClient.getCheckInDate().toString(),
                appClient.getCheckOutDate().toString(),
                CONFIRMED, appClient.getCode(), appClient.getGuests(), "972845190", 885.00));
        bookings.add(booking(2, "María Gutiérrez", "Suite Imperial", t.plusDays(3), t.plusDays(6), PENDING, "2 Adultos", 1593.00));
        bookings.add(booking(3, "Luis Paredes", "Simple", t.minusDays(9), t.minusDays(6), CANCELLED, "1 Adulto", 424.80));
        bookings.add(booking(4, "Ana Torres", "Deluxe Vista", t.plusDays(12), t.plusDays(15), CONFIRMED, "2 Adultos", 1345.20));
        bookings.add(booking(5, "Carlos Flores", "Doble Superior", t.plusDays(21), t.plusDays(24), PENDING, "2 Adultos, 1 Niño", 885.00));
        bookings.add(booking(6, "Jorge Mendoza", "Suite Imperial", t, t.plusDays(3), CONFIRMED, "2 Adultos", 1593.00));
        bookings.add(booking(7, "Patricia Ramos", "Simple", t.minusDays(2), t.minusDays(1), CANCELLED, "1 Adulto", 141.60));
        bookings.add(booking(8, "Sofía Ramírez", "Suite Imperial", t.plusDays(1), t.plusDays(4), CONFIRMED, "2 Adultos", 1593.00));
        bookings.add(booking(9, "Diego Flores", "Deluxe Vista", t.minusDays(2), t, CONFIRMED, "1 Adulto", 896.80));
        bookings.add(booking(10, "Valeria Quispe", "Doble Superior", t.plusDays(5), t.plusDays(8), PENDING, "2 Adultos, 2 Niños", 885.00));
        bookings.add(booking(11, "Kenji Tanaka", "Simple", t.minusDays(15), t.minusDays(12), CANCELLED, "1 Adulto", 424.80));
        bookings.add(booking(12, "Emma Schneider", "Suite Imperial", t.plusDays(30), t.plusDays(34), PENDING, "2 Adultos", 2124.00));
    }

    private static Booking booking(int id, String guest, String room, LocalDate in, LocalDate out,
                                   String status, String guests, double total) {
        return new Booking(id, guest, room,
                Reservation.formatShort(in),   // fecha de display
                Reservation.formatShort(out),
                in.toString(),                 // ISO "yyyy-MM-dd" para el filtro por rango
                out.toString(),
                status,
                String.format(java.util.Locale.US, "HG-%05d", 40000 + id * 7), guests,
                String.format(java.util.Locale.US, "9%08d", 10000000 + id * 1111111), total);
    }

    public static synchronized List<Booking> getAll() {
        return new ArrayList<>(bookings);
    }

    public static synchronized Booking findById(int id) {
        for (Booking b : bookings) {
            if (b.getId() == id) return b;
        }
        return bookings.get(0);
    }

    /** Reservas activas (confirmadas): son las que tienen chat habilitado con el hotel. */
    public static synchronized List<Booking> getActive() {
        List<Booking> result = new ArrayList<>();
        for (Booking b : bookings) {
            if (CONFIRMED.equals(b.getEstado())) result.add(b);
        }
        return result;
    }

    public static synchronized void setStatus(int id, String status) {
        findById(id).setEstado(status);
    }
}