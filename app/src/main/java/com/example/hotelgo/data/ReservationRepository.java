package com.example.hotelgo.data;

import android.content.Context;
import androidx.annotation.Nullable;
import com.example.hotelgo.firestore.ReservaDto;
import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.storage.StorageHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Reservas creadas por el cliente; no contiene reservas de demostración. */
public final class ReservationRepository {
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
        List<Integer> roomIds = new ArrayList<>();
        String guests, status, code;
        long checkInDay, checkOutDay;
        double total;
        long checkinEn;
        int children, pets;
        boolean accessibleNeeded;
        List<String> additionalServices = new ArrayList<>();
    }

    /** El archivo incluye el uid: antes era el mismo para cualquier cuenta de cliente en este celular. */
    private static String archivo() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return "reservas_cliente_" + (user != null ? user.getUid() : "anonimo") + ".json";
    }

    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        Snapshot saved = StorageHelper.leerJsonInterno(appContext, archivo(), Snapshot.class);
        if (saved == null) return;
        if (saved.creadas != null) {
            for (Stored s : saved.creadas) {
                Reservation r = new Reservation(s.id, s.hotelId, s.roomId, s.guests, s.status,
                        LocalDate.ofEpochDay(s.checkInDay), LocalDate.ofEpochDay(s.checkOutDay), s.code);
                r.setTotal(s.total);
                r.setAdditionalServices(s.additionalServices);
                r.setCheckinEn(s.checkinEn);
                r.setParty(s.children, s.pets, s.accessibleNeeded);
                if (s.roomIds != null && !s.roomIds.isEmpty()) r.setRoomIds(s.roomIds);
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
        /** El hotel puso la habitación en mantenimiento: ya no se puede reservar. */
        default void onRoomInMaintenance() { onRoomTaken(); }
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
        create(hotelId, java.util.Collections.singletonList(roomId), guests, checkIn, checkOut, total, services, false,
                callback);
    }

    /**
     * Una reserva con una o varias habitaciones del mismo hotel: un solo código, un solo pago y las mismas fechas.
     * Si alguna está ocupada o en mantenimiento no se crea nada.
     */
    public static void create(int hotelId, List<Integer> roomIds, String guests, LocalDate checkIn,
                              LocalDate checkOut, double total, List<String> services, boolean accessibleNeeded,
                              CreateCallback callback) {
        create(hotelId, roomIds, guests, checkIn, checkOut, total, services, accessibleNeeded, callback, 1);
    }

    private static void create(int hotelId, List<Integer> roomIds, String guests, LocalDate checkIn,
                               LocalDate checkOut, double total, List<String> services, boolean accessibleNeeded,
                               CreateCallback callback, int attempt) {
        for (int roomId : roomIds) {
            if (RoomRepository.isInMaintenance(hotelId, roomId)) {
                callback.onRoomInMaintenance();
                return;
            }
        }
        // Nace pendiente: el administrador del hotel la confirma (y entonces se avisa al cliente)
        Reservation reservation = new Reservation(0, hotelId, roomIds.get(0), guests, Reservation.PENDING,
                checkIn, checkOut, newCode());
        reservation.setRoomIds(roomIds);
        reservation.setParty(com.example.hotelgo.client.SearchCriteria.getChildren(),
                com.example.hotelgo.client.SearchCriteria.getPets(), accessibleNeeded);
        reservation.setTotal(total);
        reservation.setAdditionalServices(services);
        ReservaFirestore.crear(appContext, reservation, result -> {
            switch (result) {
                case CREADA:
                    callback.onCreated(addLocal(reservation));
                    break;
                case HABITACION_OCUPADA:
                    callback.onRoomTaken();
                    break;
                case CODIGO_REPETIDO:
                    if (attempt < MAX_CODE_ATTEMPTS) {
                        create(hotelId, roomIds, guests, checkIn, checkOut, total, services, accessibleNeeded, callback,
                                attempt + 1);
                    } else {
                        callback.onError(new IllegalStateException("No se pudo generar un código de reserva"));
                    }
                    break;
            }
        }, callback::onError);
    }

    private static synchronized Reservation addLocal(Reservation created) {
        // El listener de Firestore puede traerla antes de que termine la transacción: no se duplica
        Reservation existing = findByCode(created.getCode());
        if (existing != null) return existing;
        Reservation reservation = new Reservation(nextId++, created.getHotelId(), created.getRoomId(),
                created.getGuests(), created.getStatus(), created.getCheckInDate(), created.getCheckOutDate(),
                created.getCode());
        reservation.setTotal(created.getTotal());
        reservation.setAdditionalServices(created.getAdditionalServices());
        reservation.setRoomIds(created.getRoomIds());
        reservation.setParty(created.getChildren(), created.getPets(), created.isAccessibleNeeded());
        reservations.add(reservation);
        persist();
        return reservation;
    }

    public interface OnServiceAdded {
        void onListo();
        void onError(Exception e);
    }

    /**
     * El cliente pide un servicio adicional con costo durante su estadía: primero se registra el consumo
     * (reservationCode, hotelId, serviceId, precio, cantidad, fecha y estado de cobro: Sección 6, base real
     * del reporte de ingresos por servicio) y solo si eso se guarda se suma al total de la reserva. Antes el
     * total se modificaba de inmediato aunque la escritura remota fallara.
     */
    public static synchronized void addService(int id, int serviceId, String serviceName, double price,
                                               OnServiceAdded callback) {
        Reservation r = findById(id);
        if (r == null || !r.isActive()) {
            callback.onError(new IllegalStateException("La reserva ya no está activa"));
            return;
        }
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        com.example.hotelgo.firestore.ConsumoServicioFirestore.registrar(r.getCode(), r.getHotelId(), serviceId,
                serviceName, price, 1, user != null ? user.getUid() : null,
                new com.example.hotelgo.firestore.ConsumoServicioFirestore.OnResultado() {
                    @Override
                    public void onListo() {
                        List<String> services;
                        double total;
                        synchronized (ReservationRepository.class) {
                            services = r.getAdditionalServices();
                            services.add(serviceName);
                            r.setAdditionalServices(services);
                            total = r.getTotal() + price;
                            r.setTotal(total);
                            persist();
                        }
                        ReservaFirestore.actualizarServicios(r.getCode(), services, total);
                        callback.onListo();
                    }

                    @Override
                    public void onError(Exception e) {
                        callback.onError(e);
                    }
                });
    }

    /** Descuenta un traslado pagado que se canceló o que ningún taxista aceptó. No hace nada si no se cobró. */
    public static synchronized void quitarTraslado(String code, boolean llegada) {
        Reservation r = findByCode(code);
        if (r == null || !r.isActive()) return;
        List<String> services = r.getAdditionalServices();
        String linea = Traslado.cobrado(services, llegada);
        if (linea == null) return;
        services.remove(linea);
        r.setAdditionalServices(services);
        r.setTotal(r.getTotal() - Traslado.precioDe(linea));
        persist();
        ReservaFirestore.actualizarServicios(r.getCode(), services, r.getTotal());
    }

    public static void complete(int id) {
        setStatus(id, Reservation.COMPLETED);
        Reservation r = findById(id);
        // El huésped ya hizo checkout: la habitación queda libre para otros clientes (antes seguía "ocupada"
        // para ellos hasta la fecha de salida original)
        if (r != null) ReservaFirestore.liberarNoches(r);
    }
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
        ReservaFirestore.guardar(appContext, r);
    }

    // ───────────── Sincronización con Firestore (lo que cambia el hotel o pasó en otro celular) ─────────────

    /** Cambio de estado que hizo el hotel sobre una reserva de este cliente. */
    public interface StatusChangeListener {
        void onStatusChanged(Reservation reservation, String previousStatus);
    }

    private static final List<Runnable> listeners = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    /**
     * Aplica las reservas del cliente que llegan de Firestore: actualiza el estado si el hotel lo cambió y
     * agrega las que no están en este celular (p. ej. se hicieron en otro o se reinstaló la app).
     * Firestore es la fuente de verdad del estado.
     */
    private static final java.util.Set<String> nochesLiberadas = new java.util.HashSet<>();

    public static void applyRemote(List<ReservaDto> remote, @Nullable StatusChangeListener onChange) {
        // Una reserva cancelada o con checkout hecho nunca debe seguir ocupando la habitación (p. ej. si antes no
        // se borraron sus noches): se vuelven a liberar una vez por sesión
        for (ReservaDto dto : remote) {
            if (dto.getCodigo() != null && (Reservation.CANCELLED.equals(dto.getEstado())
                    || Reservation.COMPLETED.equals(dto.getEstado()))) {
                boolean primera;
                synchronized (nochesLiberadas) {
                    primera = nochesLiberadas.add(dto.getCodigo());
                }
                if (primera) ReservaFirestore.liberarPorCodigo(dto.getCodigo());
            }
        }
        List<Object[]> changes = new ArrayList<>();
        boolean changed = false;
        synchronized (ReservationRepository.class) {
            java.util.Set<String> codigosRemotos = new java.util.HashSet<>();
            for (ReservaDto dto : remote) {
                if (dto.getCodigo() == null || dto.getEstado() == null || dto.getCheckIn() == null
                        || dto.getCheckOut() == null) continue;
                codigosRemotos.add(dto.getCodigo());
                Reservation local = findByCode(dto.getCodigo());
                if (local == null) {
                    Reservation r = new Reservation(nextId++, dto.getHotelId(), dto.getHabitacionId(),
                            dto.getHuespedes(), dto.getEstado(), LocalDate.parse(dto.getCheckIn()),
                            LocalDate.parse(dto.getCheckOut()), dto.getCodigo());
                    r.setTotal(dto.getTotal());
                    r.setAdditionalServices(dto.getServicios());
                    r.setRoomIds(dto.idsDeHabitaciones());
                    r.setCheckinEn(dto.getCheckinEn());
                    r.setParty(dto.getNinos(), dto.getMascotas(), dto.isNecesitaAccesible());
                    reservations.add(r);
                    changed = true;
                } else if (local.getHotelId() != dto.getHotelId() || local.getRoomId() != dto.getHabitacionId()) {
                    // El hotel o la habitación cambiaron en Firestore (p. ej. se corrigió el dato): la copia de este
                    // celular quedaba apuntando a una habitación que ya no existe y el detalle no abría. Se reemplaza
                    // conservando su id local.
                    Reservation r = new Reservation(local.getId(), dto.getHotelId(), dto.getHabitacionId(),
                            dto.getHuespedes(), dto.getEstado(), LocalDate.parse(dto.getCheckIn()),
                            LocalDate.parse(dto.getCheckOut()), dto.getCodigo());
                    r.setTotal(dto.getTotal());
                    r.setAdditionalServices(dto.getServicios());
                    r.setRoomIds(dto.idsDeHabitaciones());
                    r.setCheckinEn(dto.getCheckinEn());
                    r.setParty(dto.getNinos(), dto.getMascotas(), dto.isNecesitaAccesible());
                    reservations.set(reservations.indexOf(local), r);
                    changed = true;
                } else {
                    if (!dto.getEstado().equals(local.getStatus())) {
                        String previous = local.getStatus();
                        local.setStatus(dto.getEstado());
                        changes.add(new Object[]{local, previous});
                        changed = true;
                    }
                    if (dto.getCheckinEn() != local.getCheckinEn()) {
                        local.setCheckinEn(dto.getCheckinEn());
                        changed = true;
                    }
                    // Fechas: antes solo se sincronizaban el estado y el check-in, así que un cambio de fechas hecho
                    // en Firestore no llegaba nunca a la reserva ya guardada en este celular
                    try {
                        LocalDate nuevoIn = LocalDate.parse(dto.getCheckIn());
                        LocalDate nuevoOut = LocalDate.parse(dto.getCheckOut());
                        if (!nuevoIn.equals(local.getCheckInDate()) || !nuevoOut.equals(local.getCheckOutDate())) {
                            local.setDates(nuevoIn, nuevoOut);
                            changed = true;
                        }
                    } catch (java.time.format.DateTimeParseException ignored) {
                        // fecha ilegible en Firestore: se conservan las locales
                    }
                }
            }
            // "remote" es el conjunto COMPLETO de reservas del cliente autenticado (ReservaFirestore.escucharDelCliente
            // filtra por su uid). Lo que haya quedado en memoria y ya no esté ahí no es suyo: o cambió de cuenta en
            // este celular (antes esas reservas se quedaban mezcladas con las de la cuenta nueva) o Firestore ya no
            // la reporta. Se saca para que el conjunto en memoria quede igual al remoto.
            if (reservations.removeIf(r -> !codigosRemotos.contains(r.getCode()))) changed = true;
            if (changed) persist();
        }
        if (onChange != null) {
            for (Object[] c : changes) onChange.onStatusChanged((Reservation) c[0], (String) c[1]);
        }
        if (changed) for (Runnable listener : listeners) listener.run();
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
            s.checkinEn = r.getCheckinEn();
            s.children = r.getChildren();
            s.pets = r.getPets();
            s.accessibleNeeded = r.isAccessibleNeeded();
            s.roomIds = r.getRoomIds();
            snapshot.creadas.add(s);
        }
        Context context = appContext;
        String archivo = archivo();
        writer.execute(() -> StorageHelper.guardarJsonInterno(context, archivo, snapshot));
    }

    /** Al cerrar sesión o cambiar de cuenta: nada de esta cuenta debe seguir en memoria para la siguiente. */
    public static synchronized void reset() {
        reservations.clear();
        nextId = 1;
        nochesLiberadas.clear();
        appContext = null;
    }
}
