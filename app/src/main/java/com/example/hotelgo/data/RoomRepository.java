package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Room;
import com.example.hotelgo.storage.StorageHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class RoomRepository {

    // Tipos de habitación extra que se agregan después de las 3 base (id 4 en adelante)
    private static final String[] EXTRA_NAMES = {
            "Doble Estándar", "Matrimonial con Vista", "Familiar", "Junior Suite"
    };
    private static final double[] EXTRA_PRICES = {180.0, 290.0, 340.0, 390.0};
    private static final int[] EXTRA_GUESTS = {2, 2, 4, 3};
    private static final String[] EXTRA_BEDS = {"2 Camas Twin", "1 Cama Queen", "2 Camas Queen + 1 Sofá cama", "1 Cama King + 1 Sofá"};
    private static final int[] EXTRA_IMAGES = {R.drawable.room_simple, R.drawable.room_doble_superior,
            R.drawable.room_suite_imperial, R.drawable.room_doble_superior};

    /**
     * Habitaciones de un hotel. Las 3 primeras (ids 1-3) existen en todos los hoteles porque las
     * usan las reservas del cliente; en los hoteles 1 y 2 conservan su precio original, en el resto
     * el precio se ajusta a la categoría del hotel. Cada hotel suma 1 a 4 tipos extra.
     */
    public static List<Room> getRooms(int hotelId) {
        double factor = priceFactor(hotelId);
        List<Room> rooms = new ArrayList<>();
        rooms.add(new Room(1, "Habitación Simple", round(120.0 * factor), 1, "1 Cama Single", R.drawable.room_simple));
        rooms.add(new Room(2, "Doble Superior", round(250.0 * factor), 2, "1 Cama King", R.drawable.room_doble_superior));
        rooms.add(new Room(3, "Suite Imperial", round(450.0 * factor), 2, "2 Camas Queen", R.drawable.room_suite_imperial));

        int extras = 1 + (hotelId % 4); // 1 a 4 tipos extra según el hotel
        for (int i = 0; i < extras; i++) {
            rooms.add(new Room(4 + i, EXTRA_NAMES[i], round(EXTRA_PRICES[i] * factor), EXTRA_GUESTS[i],
                    EXTRA_BEDS[i], EXTRA_IMAGES[i]));
        }
        return rooms;
    }

    public static Room findById(int hotelId, int roomId) {
        List<Room> rooms = getRooms(hotelId);
        for (Room r : rooms) {
            if (r.getId() == roomId) return r;
        }
        return rooms.get(0);
    }

    /** Hoteles 1 y 2 a precio base (sus reservas ya tienen totales calculados). */
    private static double priceFactor(int hotelId) {
        switch (hotelId) {
            case 4: case 8: case 12: return 1.6;  // lujo
            case 3: case 6: case 9: return 1.25;
            case 7: case 10: case 13: return 1.1;
            case 5: case 11: case 14: return 0.9;
            default: return 1.0;
        }
    }

    private static double round(double price) {
        return Math.round(price / 5.0) * 5.0; // precios redondeados a múltiplos de S/ 5
    }

    // ---- Inventario de habitaciones del hotel (vista del administrador) ----

    public static final String[] ADMIN_ROOM_TYPES = {"Estándar", "Económica", "Doble Superior", "Deluxe Vista", "Suite", "Lux"};

    private static final List<Room> adminRooms = new ArrayList<>();

    static {
        adminRooms.add(new Room("Hab. 101", "Doble Superior", "S/ 280", "available", 2, 0, 28));
        adminRooms.add(new Room("Hab. 102", "Doble Superior", "S/ 280", "occupied", 2, 1, 28));
        adminRooms.add(new Room("Hab. 201", "Suite", "S/ 450", "available", 2, 2, 45));
        adminRooms.add(new Room("Hab. 203", "Económica", "S/ 150", "maintenance", 1, 0, 16));
        adminRooms.add(new Room("Hab. 301", "Deluxe Vista", "S/ 380", "available", 2, 1, 36));
        adminRooms.add(new Room("Hab. 305", "Lux", "S/ 520", "occupied", 3, 1, 52));
        adminRooms.add(new Room("Hab. 108", "Estándar", "S/ 190", "maintenance", 2, 0, 20));
        adminRooms.add(new Room("Hab. 204", "Deluxe Vista", "S/ 380", "occupied", 2, 1, 36));
        adminRooms.add(new Room("Hab. 103", "Económica", "S/ 150", "occupied", 1, 0, 16));
        adminRooms.add(new Room("Hab. 105", "Estándar", "S/ 190", "available", 2, 0, 20));
        adminRooms.add(new Room("Hab. 202", "Deluxe Vista", "S/ 380", "occupied", 2, 1, 36));
        adminRooms.add(new Room("Hab. 205", "Doble Superior", "S/ 280", "available", 2, 1, 28));
        adminRooms.add(new Room("Hab. 302", "Suite", "S/ 450", "available", 2, 2, 45));
        adminRooms.add(new Room("Hab. 303", "Lux", "S/ 520", "maintenance", 3, 1, 52));
    }

    private static boolean adminRoomsLoaded = false;

    /**
     * Lab 5: carga las habitaciones del admin desde el caché local (una sola vez por proceso).
     * Sin esto el repositorio arranca siempre con la semilla y, al registrar una habitación,
     * el caché se sobrescribía con semilla + la nueva, perdiendo las de sesiones anteriores.
     * Si no hay caché todavía, la semilla se guarda como caché inicial.
     */
    public static synchronized void initAdminRooms(Context context) {
        if (adminRoomsLoaded) return;
        adminRoomsLoaded = true;

        Context appContext = context.getApplicationContext();
        Room[] cached = StorageHelper.leerJsonInterno(appContext, StorageHelper.HABITACIONES_CACHE, Room[].class);
        if (cached != null) {
            adminRooms.clear();
            adminRooms.addAll(Arrays.asList(cached));
        } else {
            StorageHelper.guardarJsonInterno(appContext, StorageHelper.HABITACIONES_CACHE, adminRooms);
        }
    }

    public static synchronized List<Room> getAdminRooms() {
        return new ArrayList<>(adminRooms);
    }

    public static synchronized boolean existsAdminRoom(String numero) {
        for (Room r : adminRooms) {
            if (r.getNumero().equalsIgnoreCase(numero)) return true;
        }
        return false;
    }

    public static synchronized void addAdminRoom(Room room) {
        adminRooms.add(0, room);
    }

    /** Reemplaza la habitación con el mismo número (uso en modo edición). */
    public static synchronized void updateAdminRoom(Room room) {
        for (int i = 0; i < adminRooms.size(); i++) {
            if (adminRooms.get(i).getNumero().equalsIgnoreCase(room.getNumero())) {
                adminRooms.set(i, room);
                return;
            }
        }
        adminRooms.add(0, room);
    }
}
