package com.example.hotelgo.data;

import android.content.Context;
import androidx.annotation.Nullable;
import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.storage.StorageHelper;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Reservas creadas por el cliente; no contiene reservas de demostración. */
public final class ReservationRepository {
    private static final String FILE = "reservas_cliente.json";
    private static final List<Reservation> reservations = new ArrayList<>();
    private static int nextId = 1;
    private static final ExecutorService writer = Executors.newSingleThreadExecutor();
    private static Context appContext;
    private ReservationRepository() {}

    private static final class Snapshot {
        int nextId;
        List<Stored> creadas = new ArrayList<>();
    }
    private static final class Stored {
        int id, hotelId, roomId;
        String guests, status, code;
        long checkInDay, checkOutDay;
        double total;
        List<String> additionalServices = new ArrayList<>();
    }

    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        Snapshot saved = StorageHelper.leerJsonInterno(appContext, FILE, Snapshot.class);
        if (saved == null) return;
        if (saved.creadas != null) {
            for (Stored s : saved.creadas) {
                Reservation r = new Reservation(s.id, s.hotelId, s.roomId, s.guests, s.status,
                        LocalDate.ofEpochDay(s.checkInDay), LocalDate.ofEpochDay(s.checkOutDay), s.code);
                r.setTotal(s.total);
                r.setAdditionalServices(s.additionalServices);
                reservations.add(r);
                nextId = Math.max(nextId, s.id + 1);
            }
        }
        nextId = Math.max(nextId, saved.nextId);
    }

    public static synchronized List<Reservation> get(boolean past) {
        List<Reservation> result = new ArrayList<>();
        for (Reservation r : reservations) if (r.isActive() != past) result.add(r);
        result.sort((a, b) -> past ? b.getCheckInDate().compareTo(a.getCheckInDate())
                : a.getCheckInDate().compareTo(b.getCheckInDate()));
        return result;
    }
    public static synchronized List<Reservation> getByStatus(String status) {
        List<Reservation> result = new ArrayList<>();
        for (Reservation r : reservations) if (status.equals(r.getStatus())) result.add(r);
        result.sort((a, b) -> b.getCheckInDate().compareTo(a.getCheckInDate()));
        return result;
    }
    public static synchronized List<Reservation> getAll() { return new ArrayList<>(reservations); }
    public static synchronized int count() { return reservations.size(); }
    @Nullable public static synchronized Reservation findById(int id) {
        for (Reservation r : reservations) if (r.getId() == id) return r;
        return null;
    }
    @Nullable public static synchronized Reservation findByCode(String code) {
        for (Reservation r : reservations) if (r.getCode().equals(code)) return r;
        return null;
    }
    @Nullable public static synchronized Reservation findOverlap(LocalDate checkIn, LocalDate checkOut) {
        for (Reservation r : reservations) if (r.isActive() && r.overlaps(checkIn, checkOut)) return r;
        return null;
    }

    /** Respuesta de {@link #create}; siempre llega en el hilo principal. */
    public interface CreateCallback {
        void onCreated(Reservation reservation);
        /** Otro cliente ya tiene la habitación alguna de esas noches. */
        void onRoomTaken();
        /** Sin red o sin permiso: no se pudo comprobar la disponibilidad, no se creó nada. */
        void onError(Exception e);
    }

    /** Sin letras ni números que se confundan al dictarlos (O/0, I/1). */
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom random = new SecureRandom();
    /** Reintentos si el código aleatorio ya existe (32^6 ≈ mil millones de códigos: casi nunca pasa). */
    private static final int MAX_CODE_ATTEMPTS = 3;

    /**
     * Código de la reserva. Es aleatorio y no un contador local: cada celular empezaría su contador en 1 y
     * dos clientes obtendrían el mismo código, pisándose la reserva y el chat (ambos usan el código como id).
     */
    static String newCode() {
        StringBuilder sb = new StringBuilder("HG-");
        for (int i = 0; i < 6; i++) sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
        return sb.toString();
    }

    /**
     * Crea la reserva en Firestore comprobando que la habitación esté libre esas noches para cualquier
     * cliente. Solo si Firestore la acepta se agrega a la lista local.
     */
    public static void create(int hotelId, int roomId, String guests, LocalDate checkIn, LocalDate checkOut,
                              double total, List<String> services, CreateCallback callback) {
        create(hotelId, roomId, guests, checkIn, checkOut, total, services, callback, 1);
    }

    private static void create(int hotelId, int roomId, String guests, LocalDate checkIn, LocalDate checkOut,
                               double total, List<String> services, CreateCallback callback, int attempt) {
        Reservation reservation = new Reservation(0, hotelId, roomId, guests, Reservation.CONFIRMED,
                checkIn, checkOut, newCode());
        reservation.setTotal(total);
        reservation.setAdditionalServices(services);
        ReservaFirestore.crear(reservation, result -> {
            switch (result) {
                case CREADA:
                    callback.onCreated(addLocal(reservation));
                    break;
                case HABITACION_OCUPADA:
                    callback.onRoomTaken();
                    break;
                case CODIGO_REPETIDO:
                    if (attempt < MAX_CODE_ATTEMPTS) {
                        create(hotelId, roomId, guests, checkIn, checkOut, total, services, callback, attempt + 1);
                    } else {
                        callback.onError(new IllegalStateException("No se pudo generar un código de reserva"));
                    }
                    break;
            }
        }, callback::onError);
    }

    private static synchronized Reservation addLocal(Reservation created) {
        Reservation reservation = new Reservation(nextId++, created.getHotelId(), created.getRoomId(),
                created.getGuests(), created.getStatus(), created.getCheckInDate(), created.getCheckOutDate(),
                created.getCode());
        reservation.setTotal(created.getTotal());
        reservation.setAdditionalServices(created.getAdditionalServices());
        reservations.add(reservation);
        persist();
        return reservation;
    }

    public static void complete(int id) { setStatus(id, Reservation.COMPLETED); }
    public static void cancel(int id) {
        setStatus(id, Reservation.CANCELLED);
        Reservation r = findById(id);
        if (r != null) ReservaFirestore.liberarNoches(r); // la habitación vuelve a quedar libre esas noches
    }
    private static synchronized void setStatus(int id, String status) {
        Reservation r = findById(id);
        if (r == null) return;
        r.setStatus(status);
        persist();
        ReservaFirestore.guardar(r);
    }
    private static synchronized void persist() {
        if (appContext == null) return;
        Snapshot snapshot = new Snapshot();
        snapshot.nextId = nextId;
        for (Reservation r : reservations) {
            Stored s = new Stored();
            s.id = r.getId(); s.hotelId = r.getHotelId(); s.roomId = r.getRoomId();
            s.guests = r.getGuests(); s.status = r.getStatus(); s.code = r.getCode();
            s.checkInDay = r.getCheckInDate().toEpochDay(); s.checkOutDay = r.getCheckOutDate().toEpochDay();
            s.total = r.getTotal(); s.additionalServices = r.getAdditionalServices();
            snapshot.creadas.add(s);
        }
        Context context = appContext;
        writer.execute(() -> StorageHelper.guardarJsonInterno(context, FILE, snapshot));
    }
}
