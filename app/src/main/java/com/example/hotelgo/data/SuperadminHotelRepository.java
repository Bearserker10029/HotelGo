package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.SuperadminHotel;
import java.util.Arrays;
import java.util.List;

public class SuperadminHotelRepository {

    private static final List<SuperadminHotel> hoteles = Arrays.asList(
            new SuperadminHotel("Kuntur Wasi Boutique", "Cusco", 24, 4.8, "Activo", R.drawable.hotel_kuntur_wasi),
            new SuperadminHotel("Casa Andina Select", "Miraflores", 86, 4.5, "Activo", R.drawable.hotel_casa_andina),
            new SuperadminHotel("Hotel Colca Lodge", "Arequipa", 32, 0.0, "Pendiente", R.drawable.hotel_tierra_viva),
            new SuperadminHotel("Tierra Viva Piura", "Piura", 45, 4.1, "Suspendido", R.drawable.hotel_tierra_viva), // NUEVO CASO
            new SuperadminHotel("Máncora Beach House", "Máncora", 18, 4.7, "Activo", R.drawable.hotel_palacio_inka)
    );

    public static List<SuperadminHotel> getHotels() {
        return hoteles;
    }
}