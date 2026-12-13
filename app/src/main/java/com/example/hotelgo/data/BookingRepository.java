package com.example.hotelgo.data;

import androidx.annotation.Nullable;

import com.example.hotelgo.firestore.ReservaDto;
import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.Reservation;
import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Reservas del hotel del administrador. Son las mismas que crean los clientes: se leen en tiempo real de
 * la colección "reservas" de Firestore filtrando por hotelId, así el código HG que ve el admin es el mismo
 * que ve el cliente. Confirmar o cancelar escribe en Firestore y el cliente se entera en su celular.
 */
public final class BookingRepository {
    public static final String PENDING = "pending";
    public static final String CONFIRMED = "confirmed";
    public static final String CANCELLED = "cancelled";
    public static final String COMPLETED = "completed";

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("es", "PE"));

    private static final List<Booking> bookings = new ArrayList<>();
    /** id del Booking → documento original (para escribir el cambio de estado). */
    private static final Map<Integer, ReservaDto> documents = new HashMap<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static ListenerRegistration registration;
    private static int listeningHotelId;

    private BookingRepository() {}

    /** Empieza a escuchar las reservas del hotel. Idempotente para el mismo hotel. */
    public static synchronized void listen(int hotelId) {
        if (hotelId == 0 || (registration != null && listeningHotelId == hotelId)) return;
        stop();
        listeningHotelId = hotelId;
        registration = ReservaFirestore.escucharDelHotel(hotelId, BookingRepository::apply);
    }

    public static synchronized void stop() {
        if (registration != null) registration.remove();
        registration = null;
        listeningHotelId = 0;
    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    static void apply(List<ReservaDto> remote) {
        synchronized (BookingRepository.class) {
            bookings.clear();
            documents.clear();
            for (ReservaDto dto : remote) {
                Booking b = toBooking(dto);
                if (b == null) continue;
                bookings.add(b);
                documents.put(b.getId(), dto);
            }
            // Las más próximas primero
            bookings.sort((a, c) -> String.valueOf(a.getFechaCheckinIso()).compareTo(String.valueOf(c.getFechaCheckinIso())));
        }
        for (Runnable listener : listeners) listener.run();
    }

    /** El id local sale del código: es estable aunque la lista se vuelva a armar con cada cambio. */
    static int idFor(String code) {
        int hash = code.hashCode();
        return hash == Integer.MIN_VALUE ? 0 : Math.abs(hash);
    }

    @Nullable
    static Booking toBooking(ReservaDto dto) {
        if (dto.getCodigo() == null || dto.getCheckIn() == null || dto.getCheckOut() == null) return null;
        LocalDate in = LocalDate.parse(dto.getCheckIn());
        LocalDate out = LocalDate.parse(dto.getCheckOut());
        String huesped = dto.getHuesped() != null && !dto.getHuesped().trim().isEmpty() ? dto.getHuesped() : "Huésped";
        String habitacion = dto.getHabitacion() != null && !dto.getHabitacion().isEmpty()
                ? dto.getHabitacion() : "Habitación " + dto.getHabitacionId();
        Booking booking = new Booking(idFor(dto.getCodigo()), huesped, habitacion, in.format(DISPLAY), out.format(DISPLAY),
                dto.getCheckIn(), dto.getCheckOut(), toAdminStatus(dto.getEstado()), dto.getCodigo(),
                dto.getHuespedes(), dto.getTelefono() != null ? dto.getTelefono() : "", dto.getTotal());
        booking.setRoomId(dto.getHabitacionId());
        booking.setEmergencyContact(dto.getEmergenciaNombre(), dto.getEmergenciaTelefono());
        booking.setRoomIds(dto.idsDeHabitaciones());
        booking.setCheckinEn(dto.getCheckinEn());
        booking.setActualizadoEn(dto.getActualizadoEn());
        return booking;
    }

    /** Estado del cliente (Reservation.*) → estado que usan las pantallas del admin. */
    static String toAdminStatus(String estado) {
        if (Reservation.PENDING.equals(estado)) return PENDING;
        if (Reservation.CANCELLED.equals(estado)) return CANCELLED;
        if (Reservation.COMPLETED.equals(estado)) return COMPLETED;
        return CONFIRMED;
    }

    static String toReservationStatus(String adminStatus) {
        switch (adminStatus) {
            case PENDING: return Reservation.PENDING;
            case CANCELLED: return Reservation.CANCELLED;
            case COMPLETED: return Reservation.COMPLETED;
            default: return Reservation.CONFIRMED;
        }
    }

    public static synchronized List<Booking> getAll() { return new ArrayList<>(bookings); }
    @Nullable public static synchronized Booking findById(int id) {
        for (Booking b : bookings) if (b.getId() == id) return b;
        return null;
    }
    @Nullable public static synchronized Booking findByCode(String code) {
        for (Booking b : bookings) if (b.getCodigo().equals(code)) return b;
        return null;
    }
    /** Reservas activas (confirmadas): son las que pueden chatear con el hotel. */
    public static synchronized List<Booking> getActive() {
        List<Booking> result = new ArrayList<>();
        for (Booking b : bookings) if (CONFIRMED.equals(b.getEstado())) result.add(b);
        return result;
    }

    /** Registra el check-in del huésped: se ve al instante aquí y se guarda en Firestore. */
    public static void registerCheckin(Booking booking) {
        if (booking == null || booking.getCheckinEn() > 0) return;
        synchronized (BookingRepository.class) {
            booking.setCheckinEn(System.currentTimeMillis());
        }
        ReservaFirestore.registrarCheckin(booking.getCodigo());
    }

    /** Confirmar o cancelar desde el hotel: se ve al instante aquí y se guarda en Firestore para el cliente. */
    public static void setStatus(int id, String status) {
        ReservaDto dto;
        synchronized (BookingRepository.class) {
            Booking booking = findById(id);
            if (booking == null) return;
            booking.setEstado(status);
            dto = documents.get(id);
        }
        if (dto != null) ReservaFirestore.cambiarEstadoDesdeHotel(dto, toReservationStatus(status));
    }
}
