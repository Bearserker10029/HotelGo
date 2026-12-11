package com.example.hotelgo.data;

import com.example.hotelgo.firestore.ReservaDto;
import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.model.SuperadminReservation;
import com.example.hotelgo.superadmin.ChipFilter;
import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Reservas de todos los hoteles para el superadmin (reporte por hotel). Son las mismas de la colección
 * "reservas" que crean los clientes y gestiona cada hotel: mismo código HG en los tres roles.
 */
public class SuperadminReservationRepository {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd MMM", new Locale("es", "PE"));
    private static final List<SuperadminReservation> reservations = new ArrayList<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static final List<ReservaDto> raw = new ArrayList<>();
    private static ListenerRegistration registration;

    /** Reservas concretadas (confirmadas o completadas) y su venta. */
    public static final class Totals {
        public int count;
        public double sales;
    }

    /**
     * @param hotelId 0 = todos los hoteles
     * @param period  prefijo de la fecha de check-in: "2026-12-11" (día), "2026-12" (mes) o "2026" (año)
     */
    public static synchronized Totals totals(int hotelId, String period) {
        Totals t = new Totals();
        for (ReservaDto dto : raw) {
            if (!concretada(dto) || (hotelId != 0 && dto.getHotelId() != hotelId)) continue;
            if (dto.getCheckIn() == null || !dto.getCheckIn().startsWith(period)) continue;
            t.count++;
            t.sales += dto.getTotal();
        }
        return t;
    }

    /** Estadías de ese hotel que incluyen la noche indicada. */
    public static synchronized int staysOn(int hotelId, LocalDate night) {
        String day = night.toString();
        int count = 0;
        for (ReservaDto dto : raw) {
            if (concretada(dto) && dto.getHotelId() == hotelId && dto.getCheckIn() != null
                    && dto.getCheckOut() != null && dto.getCheckIn().compareTo(day) <= 0
                    && dto.getCheckOut().compareTo(day) > 0) count++;
        }
        return count;
    }

    private static boolean concretada(ReservaDto dto) {
        return Reservation.CONFIRMED.equals(dto.getEstado()) || Reservation.COMPLETED.equals(dto.getEstado());
    }

    /** Empieza a escuchar todas las reservas (idempotente). */
    public static synchronized void listen() {
        if (registration != null) return;
        registration = ReservaFirestore.escucharTodas(SuperadminReservationRepository::apply);
    }

    public static synchronized void stop() {
        if (registration != null) registration.remove();
        registration = null;
    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    static void apply(List<ReservaDto> remote) {
        synchronized (SuperadminReservationRepository.class) {
            reservations.clear();
            raw.clear();
            raw.addAll(remote);
            for (ReservaDto dto : remote) {
                SuperadminReservation r = toReservation(dto);
                if (r != null) reservations.add(r);
            }
        }
        for (Runnable listener : listeners) listener.run();
    }

    static SuperadminReservation toReservation(ReservaDto dto) {
        if (dto.getCodigo() == null || dto.getCheckIn() == null || dto.getCheckOut() == null) return null;
        String fechas = LocalDate.parse(dto.getCheckIn()).format(DISPLAY) + " - "
                + LocalDate.parse(dto.getCheckOut()).format(DISPLAY);
        String huesped = dto.getHuesped() != null && !dto.getHuesped().trim().isEmpty() ? dto.getHuesped() : "Huésped";
        String habitacion = dto.getHabitacion() != null && !dto.getHabitacion().isEmpty()
                ? dto.getHabitacion() : "Habitación " + dto.getHabitacionId();
        String code;
        String label;
        if (Reservation.CANCELLED.equals(dto.getEstado())) {
            code = SuperadminReservation.STATUS_CANCELLED;
            label = "Cancelada";
        } else if (Reservation.PENDING.equals(dto.getEstado())) {
            code = SuperadminReservation.STATUS_PENDING;
            label = "Pendiente";
        } else if (Reservation.COMPLETED.equals(dto.getEstado())) {
            // Con checkout hecho sigue siendo una reserva concretada: cuenta como confirmada en los filtros
            code = SuperadminReservation.STATUS_CONFIRMED;
            label = "Completada";
        } else {
            code = SuperadminReservation.STATUS_CONFIRMED;
            label = "Confirmada";
        }
        return new SuperadminReservation(dto.getHotelId(), huesped, label, code, dto.getCodigo(), fechas, habitacion);
    }

    public static synchronized List<SuperadminReservation> getReservations() {
        return new ArrayList<>(reservations);
    }

    /**
     * Reservas de un hotel filtradas por estado (STATUS_CONFIRMED, STATUS_PENDING, STATUS_CANCELLED;
     * null = todas) y por huésped o código.
     */
    public static List<SuperadminReservation> filter(int hotelId, String query, String statusCode) {
        String q = ChipFilter.normalize(query);
        List<SuperadminReservation> result = new ArrayList<>();
        for (SuperadminReservation r : getByHotel(hotelId)) {
            if ((statusCode == null || statusCode.equals(r.getStatusCode()))
                    && ChipFilter.matches(q, r.getGuestName(), r.getReservationCode())) {
                result.add(r);
            }
        }
        return result;
    }

    /** Reservas de un hotel en particular (detalle del hotel). */
    public static synchronized List<SuperadminReservation> getByHotel(int hotelId) {
        List<SuperadminReservation> result = new ArrayList<>();
        for (SuperadminReservation r : reservations) {
            if (r.getHotelId() == hotelId) result.add(r);
        }
        return result;
    }
}
