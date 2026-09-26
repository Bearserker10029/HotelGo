package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;

import java.util.ArrayList;
import java.util.List;

public class TaxiRepository {

    /** Monto mínimo de la reserva para acceder al taxi gratuito (cada hotel define el suyo). */
    public static double getMinAmount(int hotelId) {
        return hotelId == 1 ? 800.0 : 600.0;
    }

    public static List<Airport> getAirports(int hotelId) {
        List<Airport> airports = new ArrayList<>();
        airports.add(new Airport(1, "Aeropuerto Internacional Alejandro Velasco Astete", "CUZ", "5 km • 15 min"));
        airports.add(new Airport(2, "Aeropuerto Internacional de Chinchero", "AICC", "29 km • 45 min"));
        return airports;
    }

    public static TaxiService newService(Hotel hotel, Airport airport) {
        return new TaxiService("TX-2025-0847", hotel, airport);
    }

    /** Simula la respuesta de la API REST al asignar un taxista. */
    public static void assignDriver(TaxiService service) {
        service.assignDriver("Carlos Quispe", R.drawable.avatar_driver_carlos, 4.9f,
                "Toyota Yaris Blanco", "V2C-452", "987654321");
    }
}
