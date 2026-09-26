package com.example.hotelgo.data;

import com.example.hotelgo.model.Reservation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Reservas del cliente. En memoria hasta Lab 5/6 (storage local / Firebase). */
public class ReservationRepository {

    private static final List<Reservation> reservations = new ArrayList<>();
    private static int nextId = 4;

    static {
        LocalDate today = LocalDate.now();
        // Estadía en curso (permite probar chat y checkout)
        reservations.add(new Reservation(1, 1, 2, "2 Adultos", Reservation.CONFIRMED,
                today.minusDays(2), today.plusDays(1), "HG-12345"));
        // Reserva futura
        reservations.add(new Reservation(3, 3, 3, "2 Adultos", Reservation.CONFIRMED,
                today.plusDays(84), today.plusDays(87), "HG-20417"));
        // Reserva pasada
        reservations.add(new Reservation(2, 2, 1, "1 Adulto", Reservation.COMPLETED,
                today.minusDays(46), today.minusDays(44), "HG-98765"));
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
