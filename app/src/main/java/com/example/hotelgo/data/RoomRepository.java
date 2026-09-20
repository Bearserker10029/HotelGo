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
}
