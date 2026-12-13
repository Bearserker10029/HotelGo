package com.example.hotelgo.data;

import com.example.hotelgo.model.Amenity;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Adapta los servicios registrados por el hotel a los iconos del detalle del cliente. */
public final class AmenityRepository {
    private AmenityRepository() {}
    public static List<Amenity> getForHotel(int hotelId) {
        Hotel hotel = HotelRepository.findById(hotelId);
        double minimo = hotel != null ? hotel.getTaxiMinAmount() : 0;
        List<Amenity> amenities = new ArrayList<>();
        for (HotelService service : HotelServiceRepository.getForHotel(hotelId)) {
            amenities.add(new Amenity(service.getName(), detalle(service, minimo), service.getIconRes()));
        }
        return amenities;
    }

    private static String detalle(HotelService service, double minimo) {
        if (!service.isPaid()) return "Incluido";
        String precio = String.format(Locale.US, "S/ %.2f", service.getPrice());
        // Los traslados muestran el mismo precio del servicio y el mínimo que los vuelve gratis
        if (service.isTransfer() && minimo > 0) {
            return precio + " · gratis desde S/ " + String.format(Locale.US, "%.2f", minimo);
        }
        return "Adicional · " + precio;
    }
}
