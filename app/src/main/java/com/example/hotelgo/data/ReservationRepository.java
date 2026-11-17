package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.storage.StorageHelper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reservas del cliente. Las de ejemplo se arman en memoria con fechas relativas a hoy; lo que el usuario
 * hace en la app (reservas nuevas, checkout, cancelación) se guarda en un JSON interno y se vuelve a aplicar
 * en {@link #init(Context)}. Así la bandeja de notificaciones (también guardada) nunca apunta a una reserva
 * que ya no existe ni se repiten códigos tras reiniciar la app. Lab 6: Firebase.
 */
public class ReservationRepository {

    private static final String FILE = "reservas_cliente.json";
    private static final int FIRST_APP_ID = 9;

    private static final List<Reservation> reservations = new ArrayList<>();
    private static int nextId = FIRST_APP_ID;
    /** Cambios de estado de las reservas de ejemplo (id → estado). */
    private static final Map<String, String> seedStatusChanges = new HashMap<>();
    /** Un solo hilo: las escrituras se guardan en el orden en que ocurrieron. */
    private static final ExecutorService writer = Executors.newSingleThreadExecutor();
    private static Context appContext;

    /** Lo que se guarda en el archivo. LocalDate se guarda como día epoch para no depender de Gson con java.time. */
    private static final class Snapshot {
        int nextId;
        List<Stored> creadas = new ArrayList<>();
        Map<String, String> estados = new HashMap<>();
    }

    private static final class Stored {
        int id, hotelId, roomId;
        String guests, status, code;
        long checkInDay, checkOutDay;
    }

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

    /** Restaura las reservas creadas y los cambios de estado guardados. Idempotente; llamar al abrir el rol. */
    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();

        Snapshot saved = StorageHelper.leerJsonInterno(appContext, FILE, Snapshot.class);
        if (saved == null) return;
        if (saved.estados != null) {
            for (Map.Entry<String, String> e : saved.estados.entrySet()) {
                Reservation r = findByIdOrNull(Integer.parseInt(e.getKey()));
                if (r != null) {
                    r.setStatus(e.getValue());
                    seedStatusChanges.put(e.getKey(), e.getValue());
                }
            }
        }
        if (saved.creadas != null) {
            for (Stored s : saved.creadas) {
                if (findByIdOrNull(s.id) != null) continue;
                reservations.add(new Reservation(s.id, s.hotelId, s.roomId, s.guests, s.status,
                        LocalDate.ofEpochDay(s.checkInDay), LocalDate.ofEpochDay(s.checkOutDay), s.code));
            }
        }
        nextId = Math.max(nextId, saved.nextId);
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
        Reservation r = findByIdOrNull(id);
        return r != null ? r : reservations.get(0);
    }

    private static Reservation findByIdOrNull(int id) {
        for (Reservation r : reservations) {
            if (r.getId() == id) return r;
        }
        return null;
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
        persist();
        ReservaFirestore.guardar(reservation); // Lab 6: también en Cloud Firestore
        return reservation;
    }

    public static void complete(int id) {
        setStatus(id, Reservation.COMPLETED);
    }

    public static void cancel(int id) {
        setStatus(id, Reservation.CANCELLED);
    }

    private static void setStatus(int id, String status) {
        Reservation r = findByIdOrNull(id);
        if (r == null) return;
        r.setStatus(status);
        if (id < FIRST_APP_ID) seedStatusChanges.put(String.valueOf(id), status);
        persist();
        ReservaFirestore.guardar(r); // mismo documento (id = código): solo cambia el estado
    }

    /** La copia se arma en el hilo que llama; solo la escritura del archivo va en segundo plano. */
    private static synchronized void persist() {
        if (appContext == null) return; // init aún no se llamó (solo ocurre en pruebas)
        Snapshot snapshot = new Snapshot();
        snapshot.nextId = nextId;
        snapshot.estados.putAll(seedStatusChanges);
        for (Reservation r : reservations) {
            if (r.getId() < FIRST_APP_ID) continue;
            Stored s = new Stored();
            s.id = r.getId();
            s.hotelId = r.getHotelId();
            s.roomId = r.getRoomId();
            s.guests = r.getGuests();
            s.status = r.getStatus();
            s.code = r.getCode();
            s.checkInDay = r.getCheckInDate().toEpochDay();
            s.checkOutDay = r.getCheckOutDate().toEpochDay();
            snapshot.creadas.add(s);
        }
        Context context = appContext;
        writer.execute(() -> StorageHelper.guardarJsonInterno(context, FILE, snapshot));
    }
}
