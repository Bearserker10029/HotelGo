package com.example.hotelgo.data;

import com.example.hotelgo.model.Reservation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Reservas del cliente. En memoria hasta Lab 5/6 (storage local / Firebase). */
public class ReservationRepository {

    private static final List<Reservation> reservations = new ArrayList<>();
    private static int nextId = 9;

    // Los ids 1-3 no cambian: los usan la vista del admin, las notificaciones y el chat
    static {
        LocalDate today = LocalDate.now();
        // Estadía en curso (permite probar chat y checkout)
        reservations.add(new Reservation(1, 1, 2, "2 Adultos", Reservation.CONFIRMED,
                today.minusDays(2), today.plusDays(1), "HG-12345"));
        // Reservas futuras (sin fechas superpuestas entre sí)
        reservations.add(new Reservation(4, 6, 2, "2 Adultos", Reservation.CONFIRMED,
                today.plusDays(30), today.plusDays(34), "HG-30548"));
        reservations.add(new Reservation(3, 3, 3, "2 Adultos", Reservation.CONFIRMED,
                today.plusDays(84), today.plusDays(87), "HG-20417"));
        reservations.add(new Reservation(5, 12, 1, "1 Adulto", Reservation.PENDING,
                today.plusDays(120), today.plusDays(122), "HG-30822"));
        // Reservas pasadas
        reservations.add(new Reservation(7, 5, 2, "2 Adultos", Reservation.CANCELLED,
                today.minusDays(20), today.minusDays(18), "HG-30959"));
        reservations.add(new Reservation(2, 2, 1, "1 Adulto", Reservation.COMPLETED,
                today.minusDays(46), today.minusDays(44), "HG-98765"));
        reservations.add(new Reservation(6, 8, 3, "2 Adultos", Reservation.COMPLETED,
                today.minusDays(120), today.minusDays(117), "HG-30685"));
        reservations.add(new Reservation(8, 9, 2, "2 Adultos, 1 Niño", Reservation.COMPLETED,
                today.minusDays(200), today.minusDays(197), "HG-31096"));
    }

    /** Próximas (activas) o pasadas (completadas / canceladas), ordenadas por fecha de ingreso. */
    public static List<Reservation> get(boolean past) {
        List<Reservation> result = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.isActive() != past) result.add(r);
        }
        result.sort((a, b) -> past
                ? b.getCheckInDate().compareTo(a.getCheckInDate())
                : a.getCheckInDate().compareTo(b.getCheckInDate()));
        return result;
    }

    /** Reservas con un estado exacto (p. ej. COMPLETED o CANCELLED), de la más reciente a la más antigua. */
    public static List<Reservation> getByStatus(String status) {
        List<Reservation> result = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.getStatus().equals(status)) result.add(r);
        }
        result.sort((a, b) -> b.getCheckInDate().compareTo(a.getCheckInDate()));
        return result;
    }

    /** Copia de todas las reservas del cliente (base de las estadísticas). */
    public static List<Reservation> getAll() {
        return new ArrayList<>(reservations);
    }

    public static int count() {
        return reservations.size();
    }

    public static Reservation findById(int id) {
        for (Reservation r : reservations) {
            if (r.getId() == id) return r;
        }
        return reservations.get(0);
    }

    public static Reservation findByCode(String code) {
        for (Reservation r : reservations) {
            if (r.getCode().equals(code)) return r;
        }
        return null;
    }

    /** Un cliente no puede tener dos reservas activas con fechas superpuestas. */
    public static Reservation findOverlap(LocalDate checkIn, LocalDate checkOut) {
        for (Reservation r : reservations) {
            if (r.isActive() && r.overlaps(checkIn, checkOut)) return r;
        }
        return null;
    }

    public static Reservation create(int hotelId, int roomId, String guests, LocalDate checkIn, LocalDate checkOut) {
        int id = nextId++;
        String code = String.format(Locale.US, "HG-%05d", 30000 + id * 137);
        Reservation reservation = new Reservation(id, hotelId, roomId, guests, Reservation.CONFIRMED, checkIn, checkOut, code);
        reservations.add(reservation);
        return reservation;
    }

    public static void complete(int id) {
        findById(id).setStatus(Reservation.COMPLETED);
    }

    public static void cancel(int id) {
        findById(id).setStatus(Reservation.CANCELLED);
    }
}
