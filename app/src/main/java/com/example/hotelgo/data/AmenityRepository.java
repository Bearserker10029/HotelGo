package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Amenity;

import java.util.ArrayList;
import java.util.List;

public class AmenityRepository {

    private static final Amenity WIFI = new Amenity("WiFi", R.drawable.ic_wifi);
    private static final Amenity PISCINA = new Amenity("Piscina", R.drawable.ic_pool);
    private static final Amenity SPA = new Amenity("Spa", R.drawable.ic_spa);
    private static final Amenity RESTAURANTE = new Amenity("Restaurante", R.drawable.ic_restaurant);
    private static final Amenity TRASLADO = new Amenity("Traslado", R.drawable.ic_taxi);
    private static final Amenity TOURS = new Amenity("Tours", R.drawable.ic_mountain);
    private static final Amenity TERRAZA = new Amenity("Terraza", R.drawable.ic_sun);

    /** Servicios del hotel (4 o 5, según el tipo de hotel). */
    public static List<Amenity> getForHotel(int hotelId) {
        List<Amenity> amenities = new ArrayList<>();
        amenities.add(WIFI);
        switch (hotelId) {
            case 6: case 10:                      // playa
                amenities.add(PISCINA);
                amenities.add(TERRAZA);
                amenities.add(RESTAURANTE);
                amenities.add(TRASLADO);
                break;
            case 9: case 12: case 13: case 14:    // naturaleza
                amenities.add(TOURS);
                amenities.add(RESTAURANTE);
                amenities.add(SPA);
                amenities.add(TRASLADO);
                break;
            case 7: case 8: case 11:              // ciudad
                amenities.add(RESTAURANTE);
                amenities.add(TERRAZA);
                amenities.add(TRASLADO);
                break;
            default:                              // Cusco
                amenities.add(PISCINA);
                amenities.add(SPA);
                amenities.add(RESTAURANTE);
                if (hotelId != 1) amenities.add(TOURS);
                break;
        }
        return amenities;
    }
}
