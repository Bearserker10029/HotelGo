package com.example.hotelgo.data;

import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;
import java.util.ArrayList;
import java.util.List;

/** Configuración de taxi publicada por el hotel y servicios obtenidos de la API. */
public final class TaxiRepository {
    private TaxiRepository() {}
    public static double getMinAmount(int hotelId) {
        Hotel hotel = HotelRepository.findById(hotelId);
        return hotel != null ? hotel.getTaxiMinAmount() : 0;
    }
    /** No se inventan destinos: el hotel debe publicar sus aeropuertos para habilitar la solicitud. */
    public static List<Airport> getAirports(int hotelId) { return new ArrayList<>(); }
    public static TaxiService newService(Hotel hotel, Airport airport) {
        String code = String.format(java.util.Locale.US, "TX-%d-%04d",
                java.time.Year.now().getValue(), (int) (System.currentTimeMillis() / 1000 % 10000));
        TaxiService service = new TaxiService(code, hotel, airport);
        service.setAmount(hotel.getTaxiMinAmount());
        return service;
    }
    public static List<TaxiService> getHotelServices() { return new ArrayList<>(); }
    public static TaxiService findByGuestName(String guestName) { return null; }
    public static void assignDriver(TaxiService service) {
        // La asignación la realiza exclusivamente la API REST.
    }
}
