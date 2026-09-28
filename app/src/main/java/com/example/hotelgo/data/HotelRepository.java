package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Hotel;

import java.util.ArrayList;
import java.util.List;

public class HotelRepository {
    private static List<Hotel> hotels = new ArrayList<>();

    static {
        hotels.add(new Hotel(1, "Kuntur Wasi Boutique", 4.8f, 124, "Calle Palacio 123, Cusco", "Un refugio acogedor en el corazón de Cusco.", R.drawable.hotel_kuntur_wasi, -13.5147, -71.9754));
        hotels.add(new Hotel(2, "Tierra Viva Cusco", 4.5f, 98, "Calle Saphy 456, Cusco", "Elegancia y confort cerca de la Plaza de Armas.", R.drawable.hotel_tierra_viva, -13.5160, -71.9780));
        hotels.add(new Hotel(3, "Casa Andina Premium", 4.7f, 210, "Av. Sol 789, Cusco", "Vistas espectaculares y servicio de primera.", R.drawable.hotel_casa_andina, -13.5180, -71.9760));
        hotels.add(new Hotel(4, "Palacio del Inka", 4.9f, 340, "Plazoleta Santo Domingo, Cusco", "Historia y lujo en un palacio colonial.", R.drawable.hotel_palacio_inka, -13.5190, -71.9770));
    }

    public static List<Hotel> getFeatured() {
        return hotels.subList(0, 2);
    }

    public static List<Hotel> getSearchResults() {
        return hotels;
    }

    public static Hotel findById(int id) {
        for (Hotel h : hotels) {
            if (h.getId() == id) return h;
        }
        return hotels.get(0);
    }
}
