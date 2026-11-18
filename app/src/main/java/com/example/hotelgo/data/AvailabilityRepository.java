package com.example.hotelgo.data;

import android.util.Log;

import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.model.Room;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Disponibilidad real para las fechas que eligió el cliente. Lee la colección "ocupacion" (una noche ocupada
 * por documento, la misma que bloquea las reservas cruzadas) con un rango por fecha, así se sabe antes de
 * entrar a un hotel si le queda alguna habitación libre para esas noches y esa cantidad de huéspedes.
 */
public final class AvailabilityRepository {

    private static final String TAG = "AvailabilityRepository";

    private static LocalDate checkIn;
    private static LocalDate checkOut;
    /** hotelId → habitaciones ocupadas al menos una noche del rango. */
    private static Map<Integer, Set<Integer>> occupied = new HashMap<>();
    private static boolean ready;
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private AvailabilityRepository() {}

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    private static com.google.firebase.firestore.ListenerRegistration registration;

    /**
     * Escucha en tiempo real la ocupación de esas fechas. Antes se consultaba una sola vez y se guardaba: si el
     * cliente (u otro) cancelaba una reserva, la habitación liberada no volvía a aparecer hasta cambiar de fechas.
     * Ahora cada cambio en "ocupacion" actualiza la lista al instante. No repite el listener para las mismas fechas.
     */
    public static void request(LocalDate from, LocalDate to) {
        if (from == null || to == null) return;
        synchronized (AvailabilityRepository.class) {
            if (from.equals(checkIn) && to.equals(checkOut) && registration != null) return;
            if (registration != null) registration.remove();
            checkIn = from;
            checkOut = to;
            ready = false;
        }
        // Las noches van de check-in a la víspera del check-out: fecha >= checkIn y fecha < checkOut
        com.google.firebase.firestore.ListenerRegistration nueva = FirebaseFirestore.getInstance()
                .collection(ReservaFirestore.COLECCION_OCUPACION)
                .whereGreaterThanOrEqualTo("fecha", from.toString())
                .whereLessThan("fecha", to.toString())
                .addSnapshotListener((result, error) -> {
                    if (error != null || result == null) {
                        // Sin red no se filtra: se muestran todos y la reserva igual valida en la transacción
                        Log.w(TAG, "No se pudo consultar la disponibilidad", error);
                        synchronized (AvailabilityRepository.class) {
                            if (from.equals(checkIn) && to.equals(checkOut)) ready = false;
                        }
                        notifyChanged();
                        return;
                    }
                    List<int[]> nights = new ArrayList<>();
                    for (DocumentSnapshot doc : result.getDocuments()) {
                        Long hotel = doc.getLong("hotelId");
                        Long room = doc.getLong("habitacionId");
                        if (hotel != null && room != null) nights.add(new int[]{hotel.intValue(), room.intValue()});
                    }
                    apply(from, to, nights);
                });
        synchronized (AvailabilityRepository.class) {
            if (from.equals(checkIn) && to.equals(checkOut)) registration = nueva; else nueva.remove();
        }
    }

    /** Aplica el resultado de la consulta (visible para pruebas). */
    static void apply(LocalDate from, LocalDate to, List<int[]> nights) {
        Map<Integer, Set<Integer>> map = new HashMap<>();
        for (int[] n : nights) map.computeIfAbsent(n[0], k -> new HashSet<>()).add(n[1]);
        synchronized (AvailabilityRepository.class) {
            // Si el cliente ya cambió de fechas, este resultado es viejo
            if (!Objects.equals(from, checkIn) || !Objects.equals(to, checkOut)) return;
            occupied = map;
            ready = true;
        }
        notifyChanged();
    }

    /** true si ya se sabe la ocupación de esas fechas. */
    public static synchronized boolean isReady(LocalDate from, LocalDate to) {
        return ready && Objects.equals(from, checkIn) && Objects.equals(to, checkOut);
    }

    public static synchronized boolean isRoomFree(int hotelId, int roomId) {
        Set<Integer> rooms = occupied.get(hotelId);
        return rooms == null || !rooms.contains(roomId);
    }

    /** Habitaciones del hotel con capacidad suficiente y libres todas las noches del rango. */
    public static List<Room> freeRooms(int hotelId, int guests) {
        List<Room> result = new ArrayList<>();
        for (Room room : RoomRepository.getRooms(hotelId)) {
            if (room.getGuests() >= guests && isRoomFree(hotelId, room.getId())) result.add(room);
        }
        return result;
    }

    private static void notifyChanged() {
        for (Runnable listener : listeners) listener.run();
    }
}
