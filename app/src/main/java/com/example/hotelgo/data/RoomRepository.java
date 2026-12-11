package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.firestore.HabitacionDto;
import com.example.hotelgo.model.Room;
import com.example.hotelgo.storage.StorageHelper;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/** Habitaciones registradas por cada hotel, con caché y sincronización de Firestore. */
public final class RoomRepository {
    public static final String[] ADMIN_ROOM_TYPES = {"Estándar", "Económica", "Doble Superior", "Deluxe Vista", "Suite", "Lux"};
    private static final List<Room> adminRooms = new ArrayList<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static boolean loaded;
    private static boolean synced;

    /** false mientras no hayan llegado habitaciones (ni de la caché ni de Firestore). */
    public static synchronized boolean isSynced() { return synced || !adminRooms.isEmpty(); }
    private static Context appContext;

    private RoomRepository() {}

    public static synchronized void initAdminRooms(Context context) {
        if (loaded) return;
        loaded = true;
        appContext = context.getApplicationContext();
        Room[] cached = StorageHelper.leerJsonInterno(appContext, StorageHelper.HABITACIONES_CACHE, Room[].class);
        if (cached != null) {
            adminRooms.addAll(Arrays.asList(cached));
        }
        FirebaseFirestore.getInstance().collection("habitaciones").addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) return;
            List<Room> remote = new ArrayList<>();
            for (HabitacionDto dto : snapshot.toObjects(HabitacionDto.class)) remote.add(fromDto(dto));
            synchronized (RoomRepository.class) {
                adminRooms.clear();
                adminRooms.addAll(remote);
                synced = true;
                refreshOccupancy();
            }
            StorageHelper.guardarJsonInterno(appContext, StorageHelper.HABITACIONES_CACHE, remote);
            for (Runnable listener : listeners) listener.run();
        });
    }

    // ---- Ocupación de hoy (de las reservas del hotel del admin) ----
    /** habitación → (noche → código de la reserva que la ocupa). */
    private static final java.util.Map<Integer, java.util.Map<String, String>> nights = new java.util.HashMap<>();
    private static com.google.firebase.firestore.ListenerRegistration occupancyRegistration;
    private static int occupancyHotelId;

    /** El admin escucha las noches ocupadas de SU hotel para saber qué habitaciones están ocupadas hoy. */
    public static synchronized void listenOccupancy(int hotelId) {
        if (hotelId == 0 || (occupancyRegistration != null && occupancyHotelId == hotelId)) return;
        if (occupancyRegistration != null) occupancyRegistration.remove();
        occupancyHotelId = hotelId;
        occupancyRegistration = FirebaseFirestore.getInstance().collection("ocupacion")
                .whereEqualTo("hotelId", hotelId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) return;
                    java.util.Map<Integer, java.util.Map<String, String>> nuevo = new java.util.HashMap<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshot.getDocuments()) {
                        Long room = doc.getLong("habitacionId");
                        String fecha = doc.getString("fecha");
                        if (room == null || fecha == null) continue;
                        java.util.Map<String, String> fechas = nuevo.get(room.intValue());
                        if (fechas == null) {
                            fechas = new java.util.HashMap<>();
                            nuevo.put(room.intValue(), fechas);
                        }
                        String codigo = doc.getString("reservaCodigo");
                        fechas.put(fecha, codigo != null ? codigo : "");
                    }
                    synchronized (RoomRepository.class) {
                        nights.clear();
                        nights.putAll(nuevo);
                    }
                    refreshOccupancyAndNotify();
                });
    }

    /** Vuelve a calcular y avisa a las pantallas (p. ej. cuando el admin confirma o cancela una reserva). */
    public static void refreshOccupancyAndNotify() {
        refreshOccupancy();
        for (Runnable listener : listeners) listener.run();
    }

    /**
     * Estado de cada habitación según sus reservas de hoy (hora de Perú): con una reserva CONFIRMADA queda
     * "ocupada"; con una pendiente, "reservada" (nadie más puede tomarla mientras el hotel la confirma); las
     * canceladas o completadas no cuentan.
     */
    public static synchronized void refreshOccupancy() {
        String today = java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")).toString();
        for (Room room : adminRooms) {
            java.util.Map<String, String> fechas = nights.get(room.getId());
            String codigo = room.getHotelId() == occupancyHotelId && fechas != null ? fechas.get(today) : null;
            boolean ocupada = false;
            boolean reservada = false;
            if (codigo != null) {
                com.example.hotelgo.model.Booking booking = BookingRepository.findByCode(codigo);
                String estado = booking != null ? booking.getEstado() : null;
                if (BookingRepository.PENDING.equals(estado)) {
                    reservada = true;
                } else if (!BookingRepository.CANCELLED.equals(estado) && !BookingRepository.COMPLETED.equals(estado)) {
                    ocupada = true; // confirmada (o aún no cargó la reserva)
                }
            }
            room.setOccupiedToday(ocupada);
            room.setReservedToday(reservada);
        }
    }

    // ---- Etiquetas y precios de una reserva con una o varias habitaciones ----

    /** La habitación aunque esté en mantenimiento (una reserva ya hecha sigue usando su tarifa). */
    public static synchronized Room findAny(int hotelId, int roomId) {
        for (Room r : adminRooms) if (r.getHotelId() == hotelId && r.getId() == roomId) return r;
        return null;
    }

    /** "Simple + Doble Superior": los nombres de las habitaciones de la reserva. */
    public static synchronized String labelFor(int hotelId, List<Integer> roomIds) {
        StringBuilder sb = new StringBuilder();
        for (int id : roomIds) {
            Room room = findById(hotelId, id);
            if (room == null) {
                for (Room r : adminRooms) if (r.getHotelId() == hotelId && r.getId() == id) room = r; // en mantenimiento
            }
            if (room == null) continue;
            if (sb.length() > 0) sb.append(" + ");
            sb.append(room.getName());
        }
        return sb.toString();
    }

    /** Precio por noche de todas las habitaciones de la reserva juntas. */
    public static synchronized double nightlyTotal(int hotelId, List<Integer> roomIds) {
        double total = 0;
        for (int id : roomIds) {
            for (Room r : adminRooms) if (r.getHotelId() == hotelId && r.getId() == id) total += r.getPricePerNight();
        }
        return total;
    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    private static Room fromDto(HabitacionDto dto) {
        String price = String.format(Locale.US, "S/ %.2f", dto.getPrecioNoche());
        Room room = new Room(dto.getNumero(), dto.getTipo(), price, dto.getEstado(),
                dto.getAdultos(), dto.getNinos(), dto.getArea());
        room.setHotelId(dto.getHotelId());
        room.setClientData(stableId(dto.getNumero()), dto.getTipo(), dto.getPrecioNoche(),
                dto.getAdultos() + dto.getNinos(), dto.getNinos() > 0 ? "Capacidad familiar" : "Capacidad estándar");
        room.setImageUrl(dto.getImagenUrl());
        return room;
    }

    private static int stableId(String value) {
        int hash = value == null ? 0 : value.hashCode();
        return hash == Integer.MIN_VALUE ? 0 : Math.abs(hash);
    }

    public static synchronized List<Room> getRooms(int hotelId) {
        List<Room> rooms = new ArrayList<>();
        for (Room room : adminRooms) {
            if (room.getHotelId() == hotelId && !"maintenance".equals(room.getEstado())) rooms.add(room);
        }
        return rooms;
    }

    /** ¿El admin puso esa habitación en mantenimiento? (la lista se mantiene al día con Firestore) */
    public static synchronized boolean isInMaintenance(int hotelId, int roomId) {
        for (Room room : adminRooms) {
            if (room.getHotelId() == hotelId && room.getId() == roomId) return "maintenance".equals(room.getEstado());
        }
        return false;
    }

    public static synchronized Room findById(int hotelId, int roomId) {
        for (Room room : getRooms(hotelId)) if (room.getId() == roomId) return room;
        return null;
    }

    /** Habitaciones del hotel de ESTE admin (la colección tiene las de todos los hoteles). */
    public static synchronized List<Room> getAdminRooms() {
        refreshOccupancy(); // por si cambió el día desde la última vez
        int hotelId = AdminHotelRepository.getHotelId();
        List<Room> rooms = new ArrayList<>();
        for (Room room : adminRooms) if (room.getHotelId() == hotelId) rooms.add(room);
        return rooms;
    }
    /**
     * El número es el id del documento en Firestore: se valida contra las habitaciones de TODOS los hoteles,
     * para que un admin no pise la habitación de otro hotel con el mismo número.
     */
    public static synchronized boolean existsAdminRoom(String numero) {
        for (Room room : adminRooms) if (room.getNumero().equalsIgnoreCase(numero)) return true;
        return false;
    }
    public static synchronized void addAdminRoom(Room room) {
        assignHotel(room);
        adminRooms.add(0, room);
    }
    public static synchronized void updateAdminRoom(Room room) {
        assignHotel(room);
        for (int i = 0; i < adminRooms.size(); i++) {
            Room current = adminRooms.get(i);
            if (current.getHotelId() == room.getHotelId() && current.getNumero().equalsIgnoreCase(room.getNumero())) {
                adminRooms.set(i, room);
                return;
            }
        }
        adminRooms.add(0, room);
    }
    private static void assignHotel(Room room) {
        if (room.getHotelId() == 0) room.setHotelId(AdminHotelRepository.getHotelId());
    }

    /**
     * Fotos que el admin eligió para una habitación, solo en este celular: sin un proveedor de almacenamiento
     * (ver el plan de proyecto) una URI local de la galería no se puede subir a Firestore ni mostrarla en el
     * celular de otro admin o de un cliente, así que por ahora solo sirve para que el wizard de la habitación
     * (AdminRoomFormPhotosFragment) no las pierda entre pantallas ni al reabrir la app para editarla.
     */
    public static synchronized List<String> getLocalPhotoUris(Context context, int hotelId, String numero) {
        String[] saved = StorageHelper.leerJsonInterno(context.getApplicationContext(),
                archivoFotosLocales(hotelId, numero), String[].class);
        return saved != null ? new ArrayList<>(Arrays.asList(saved)) : new ArrayList<>();
    }

    public static synchronized void setLocalPhotoUris(Context context, int hotelId, String numero, List<String> uris) {
        StorageHelper.guardarJsonInterno(context.getApplicationContext(),
                archivoFotosLocales(hotelId, numero), uris);
    }

    private static String archivoFotosLocales(int hotelId, String numero) {
        return "fotos_habitacion_" + hotelId + "_" + numero.replace("/", "-") + ".json";
    }
}
