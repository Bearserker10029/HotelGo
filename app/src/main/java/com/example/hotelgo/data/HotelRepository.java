package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Hotel;

import java.util.ArrayList;
import java.util.List;

public class HotelRepository {
    private static List<Hotel> hotels = new ArrayList<>();

    // Los ids 1-4 no cambian: los usan las reservas del cliente y la vista del admin
    static {
        hotels.add(new Hotel(1, "Kuntur Wasi Boutique", "Cusco", 4.8f, 124, "Calle Palacio 123, Cusco",
                "Un refugio acogedor en el corazón de Cusco, a tres cuadras de la Plaza de Armas.",
                R.drawable.hotel_kuntur_wasi, -13.5147, -71.9754));
        hotels.add(new Hotel(2, "Tierra Viva Cusco", "Cusco", 4.5f, 98, "Calle Saphy 456, Cusco",
                "Elegancia y confort cerca de la Plaza de Armas.",
                R.drawable.hotel_tierra_viva, -13.5160, -71.9780));
        hotels.add(new Hotel(3, "Casa Andina Premium", "Cusco", 4.7f, 210, "Av. Sol 789, Cusco",
                "Vistas espectaculares y servicio de primera en una casona restaurada.",
                R.drawable.hotel_casa_andina, -13.5180, -71.9760));
        hotels.add(new Hotel(4, "Palacio del Inka", "Cusco", 4.9f, 340, "Plazoleta Santo Domingo, Cusco",
                "Historia y lujo en un palacio colonial frente al Qorikancha.",
                R.drawable.hotel_palacio_inka, -13.5190, -71.9770));
        hotels.add(new Hotel(5, "Mirador de los Apus", "Cusco", 4.6f, 87, "Calle Atoqsaycuchi 616, San Blas, Cusco",
                "Terrazas con vista a los apus y al barrio de San Blas.",
                R.drawable.hotel_mirador_apus, -13.5153, -71.9722));
        hotels.add(new Hotel(6, "Máncora Beach Resort", "Máncora", 4.7f, 156, "Antigua Panamericana Norte km 1164, Máncora",
                "Bungalows frente al mar, piscina infinita y surf todo el año.",
                R.drawable.hotel_mancora_beach, -4.1078, -81.0475));
        hotels.add(new Hotel(7, "Casa Andina Select Miraflores", "Lima", 4.4f, 402, "Av. Petit Thouars 5444, Miraflores, Lima",
                "Hotel urbano a pasos del Parque Kennedy y del malecón.",
                R.drawable.hotel_casa_andina, -12.1164, -77.0317));
        hotels.add(new Hotel(8, "Hotel B Barranco", "Lima", 4.9f, 231, "Jr. San Martín 301, Barranco, Lima",
                "Casona de arte restaurada en el barrio bohemio de Barranco.",
                R.drawable.hotel_tierra_viva, -12.1491, -77.0217));
        hotels.add(new Hotel(9, "Libertador Lago Titicaca", "Puno", 4.6f, 178, "Isla Esteves s/n, Puno",
                "Sobre una isla del lago navegable más alto del mundo.",
                R.drawable.hotel_palacio_inka, -15.8263, -69.9996));
        hotels.add(new Hotel(10, "Hacienda Paracas", "Paracas", 4.5f, 144, "Urb. Santo Domingo Lote 25, Paracas",
                "Frente a la bahía, con salidas a las Islas Ballestas.",
                R.drawable.hotel_mancora_beach, -13.8331, -76.2502));
        hotels.add(new Hotel(11, "Casa Arequipa", "Arequipa", 4.3f, 65, "Av. Lima 409, Vallecito, Arequipa",
                "Mansión de sillar con jardines a diez minutos de la Plaza de Armas.",
                R.drawable.hotel_tierra_viva, -16.4040, -71.5410));
        hotels.add(new Hotel(12, "Inkaterra Machu Picchu", "Aguas Calientes", 4.9f, 512, "Av. Imperio de los Incas s/n, Aguas Calientes",
                "Cabañas en medio del bosque nuboso, al pie de Machu Picchu.",
                R.drawable.hotel_mirador_apus, -13.1547, -72.5254));
        hotels.add(new Hotel(13, "Colca Lodge", "Arequipa", 4.6f, 120, "Fundo Puye, Caylloma, Arequipa",
                "Aguas termales a orillas del río Colca, cerca del mirador del cóndor.",
                R.drawable.hotel_kuntur_wasi, -15.6402, -71.6533));
        hotels.add(new Hotel(14, "Tambopata Eco Lodge", "Puerto Maldonado", 4.4f, 89, "Río Tambopata km 23, Madre de Dios",
                "Lodge en plena selva amazónica con caminatas guiadas.",
                R.drawable.hotel_casa_andina, -12.8285, -69.2856));
    }

    /** Destacados del Home: los mejor valorados. */
    public static List<Hotel> getFeatured() {
        List<Hotel> featured = new ArrayList<>(hotels);
        featured.sort((a, b) -> Float.compare(b.getRating(), a.getRating()));
        return featured.subList(0, 6);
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
