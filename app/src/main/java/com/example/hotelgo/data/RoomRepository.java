package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Room;

import java.util.ArrayList;
import java.util.List;

public class RoomRepository {
    public static List<Room> getRooms(int hotelId) {
        List<Room> rooms = new ArrayList<>();
        rooms.add(new Room(1, "Habitación Simple", 120.0, 1, "1 Cama Single", R.drawable.room_simple));
        rooms.add(new Room(2, "Doble Superior", 250.0, 2, "1 Cama King", R.drawable.room_doble_superior));
        rooms.add(new Room(3, "Suite Imperial", 450.0, 2, "2 Camas Queen", R.drawable.room_suite_imperial));
        return rooms;
    }

    public static Room findById(int hotelId, int roomId) {
        return getRooms(hotelId).get(roomId - 1);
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
}
