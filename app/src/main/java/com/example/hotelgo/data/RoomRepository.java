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
    private static Context appContext;

    private RoomRepository() {}

    public static synchronized void initAdminRooms(Context context) {
        if (loaded) return;
        loaded = true;
        appContext = context.getApplicationContext();
        Room[] cached = StorageHelper.leerJsonInterno(appContext, StorageHelper.HABITACIONES_CACHE, Room[].class);
        if (cached != null) {
            // los ids de R.drawable cambian entre compilaciones: se vuelven a resolver por nombre
            for (Room room : cached) room.setImageRes(resolveImage(room.getImageName()));
            adminRooms.addAll(Arrays.asList(cached));
        }
        FirebaseFirestore.getInstance().collection("habitaciones").addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) return;
            List<Room> remote = new ArrayList<>();
            for (HabitacionDto dto : snapshot.toObjects(HabitacionDto.class)) remote.add(fromDto(dto));
            synchronized (RoomRepository.class) {
                adminRooms.clear();
                adminRooms.addAll(remote);
            }
            StorageHelper.guardarJsonInterno(appContext, StorageHelper.HABITACIONES_CACHE, remote);
            for (Runnable listener : listeners) listener.run();
        });
    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    private static Room fromDto(HabitacionDto dto) {
        String price = String.format(Locale.US, "S/ %.2f", dto.getPrecioNoche());
        Room room = new Room(dto.getNumero(), dto.getTipo(), price, dto.getEstado(),
                dto.getAdultos(), dto.getNinos(), dto.getArea());
        room.setHotelId(dto.getHotelId());
        room.setClientData(stableId(dto.getNumero()), dto.getTipo(), dto.getPrecioNoche(),
                dto.getAdultos() + dto.getNinos(), dto.getNinos() > 0 ? "Capacidad familiar" : "Capacidad estándar",
                resolveImage(dto.getImagen()));
        room.setImageName(dto.getImagen());
        room.setImageUrl(dto.getImagenUrl());
        return room;
    }

    private static int resolveImage(String name) {
        if (appContext == null || name == null || name.trim().isEmpty()) return 0;
        return appContext.getResources().getIdentifier(name, "drawable", appContext.getPackageName());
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
}
