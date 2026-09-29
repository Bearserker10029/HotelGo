package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.superadmin.ChipFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SuperadminHotelRepository {

    private static final List<SuperadminHotel> hoteles = Arrays.asList(
            new SuperadminHotel(1, "Kuntur Wasi Boutique", "Cusco", 24, 4.8, "Activo", R.drawable.hotel_kuntur_wasi,
                    186, 78, 45200),
            new SuperadminHotel(2, "Casa Andina Select", "Miraflores", 86, 4.5, "Activo", R.drawable.hotel_casa_andina,
                    412, 71, 98350),
            new SuperadminHotel(3, "Hotel Colca Lodge", "Arequipa", 32, 0.0, "Pendiente", R.drawable.hotel_tierra_viva,
                    0, 0, 0),
            new SuperadminHotel(4, "Tierra Viva Piura", "Piura", 45, 4.1, "Suspendido", R.drawable.hotel_tierra_viva, // NUEVO CASO
                    23, 12, 6900),
            new SuperadminHotel(5, "Máncora Beach House", "Máncora", 18, 4.7, "Activo", R.drawable.hotel_palacio_inka,
                    97, 84, 38800),
            new SuperadminHotel(6, "Sunrise Lima", "Lima", 60, 0.0, "Pendiente", R.drawable.hotel_casa_andina,
                    0, 0, 0),
            new SuperadminHotel(7, "Libertador Lago Titicaca", "Puno", 74, 4.6, "Activo", R.drawable.hotel_mirador_apus,
                    268, 69, 71400),
            new SuperadminHotel(8, "Paracas Bay Resort", "Paracas", 52, 4.4, "Activo", R.drawable.hotel_mancora_beach,
                    154, 66, 52300),
            new SuperadminHotel(9, "Inkaterra Selva", "Puerto Maldonado", 28, 4.3, "Suspendido", R.drawable.hotel_tierra_viva,
                    31, 18, 9800)
    );

    public static List<SuperadminHotel> getHotels() {
        return hoteles;
    }

    /** Filtro por estado ("Activo", "Pendiente", "Suspendido"; null = todos) y por nombre o ciudad. */
    public static List<SuperadminHotel> filter(String query, String estado) {
        String q = ChipFilter.normalize(query);
        List<SuperadminHotel> result = new ArrayList<>();
        for (SuperadminHotel h : hoteles) {
            if ((estado == null || estado.equalsIgnoreCase(h.getEstado())) && ChipFilter.matches(q, h.getNombre(), h.getCiudad())) {
                result.add(h);
            }
        }
        return result;
    }

    public static SuperadminHotel findById(int id) {
        for (SuperadminHotel h : hoteles) {
            if (h.getId() == id) return h;
        }
        return hoteles.get(0);
    }
}
