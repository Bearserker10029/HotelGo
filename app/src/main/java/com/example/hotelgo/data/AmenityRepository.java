package com.example.hotelgo.data;

import com.example.hotelgo.model.Amenity;
import com.example.hotelgo.model.HotelService;

import java.util.ArrayList;
import java.util.List;

/** Adapta los servicios registrados por el hotel a los iconos del detalle del cliente. */
public final class AmenityRepository {
    private AmenityRepository() {}
    public static List<Amenity> getForHotel(int hotelId) {
        List<Amenity> amenities = new ArrayList<>();
        for (HotelService service : HotelServiceRepository.getForHotel(hotelId)) {
            amenities.add(new Amenity(service.getName(),
                    service.isPaid() ? String.format(java.util.Locale.US, "Adicional · S/ %.2f", service.getPrice())
                            : "Incluido",
                    service.getIconRes()));
        }
        return amenities;
    }
}
