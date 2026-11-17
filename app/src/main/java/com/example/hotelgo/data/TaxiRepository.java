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

    /** Aeropuertos cercanos a la ciudad del hotel (el cliente elige a cuál ir). */
    public static List<Airport> getAirports(int hotelId) {
        List<Airport> airports = new ArrayList<>();
        switch (HotelRepository.findById(hotelId).getCity()) {
            case "Lima":
                airports.add(new Airport(3, "Aeropuerto Internacional Jorge Chávez", "LIM", "18 km • 40 min"));
                break;
            case "Máncora":
                airports.add(new Airport(4, "Aeropuerto de Talara Capitán Víctor Montes", "TYL", "72 km • 1 h 10 min"));
                airports.add(new Airport(5, "Aeropuerto de Tumbes Pedro Canga", "TBP", "110 km • 1 h 40 min"));
                break;
            case "Puno":
                airports.add(new Airport(6, "Aeropuerto Internacional Inca Manco Cápac", "JUL", "45 km • 50 min"));
                break;
            case "Paracas":
                airports.add(new Airport(7, "Aeropuerto de Pisco Capitán Renán Elías Olivera", "PIO", "22 km • 25 min"));
                airports.add(new Airport(3, "Aeropuerto Internacional Jorge Chávez", "LIM", "250 km • 3 h 30 min"));
                break;
            case "Arequipa":
                airports.add(new Airport(8, "Aeropuerto Internacional Rodríguez Ballón", "AQP", "8 km • 20 min"));
                break;
            case "Puerto Maldonado":
                airports.add(new Airport(9, "Aeropuerto Internacional Padre Aldamiz", "PEM", "30 km • 45 min"));
                break;
            default: // Cusco y Aguas Calientes
                airports.add(new Airport(1, "Aeropuerto Internacional Alejandro Velasco Astete", "CUZ", "5 km • 15 min"));
                airports.add(new Airport(2, "Aeropuerto Internacional de Chinchero", "AICC", "29 km • 45 min"));
                break;
        }
        return airports;
    }

    public static TaxiService newService(Hotel hotel, Airport airport) {
        // Lab 6: código único por pedido (es el id del documento en la colección "viajes" de Firestore)
        String code = String.format(java.util.Locale.US, "TX-%d-%04d",
                java.time.Year.now().getValue(), (int) (System.currentTimeMillis() / 1000 % 10000));
        return new TaxiService(code, hotel, airport);
    }

    /**
     * Servicios de taxi de los huéspedes del hotel, vistos por el admin.
     * Vendrán de la API REST de gestión de taxistas; por ahora son estáticos.
     */
    public static List<TaxiService> getHotelServices() {
        Hotel hotel = HotelRepository.findById(1);
        List<Airport> airports = getAirports(1);
        List<TaxiService> services = new ArrayList<>();

        TaxiService s1 = new TaxiService("TX-2025-0851", hotel, airports.get(0));
        s1.setGuestName("Ana Castillo");
        s1.assignDriver("Carlos Quispe", R.drawable.avatar_driver_carlos, 4.9f, "Toyota Yaris Blanco", "V2C-452", "987654321");
        s1.setStatus(TaxiService.EN_CAMINO);
        s1.setEtaMinutes(4);
        services.add(s1);

        TaxiService s2 = new TaxiService("TX-2025-0849", hotel, airports.get(1));
        s2.setGuestName("Luis Paredes");
        s2.assignDriver("Miguel Condori", 0, 4.7f, "Hyundai Accent Gris", "C4F-218", "956112233");
        s2.setStatus(TaxiService.ASIGNADO);
        s2.setEtaMinutes(12);
        services.add(s2);

        TaxiService s3 = new TaxiService("TX-2025-0842", hotel, airports.get(0));
        s3.setGuestName("Roberto Díaz");
        s3.assignDriver("Rosa Huamán", 0, 4.8f, "Kia Rio Rojo", "A7K-903", "944556677");
        s3.setStatus(TaxiService.FINALIZADO);
        services.add(s3);

        // Vinculado a la reserva activa #1 (Harold Cueva): permite probar el drill-down
        // desde el detalle de la reserva hasta el estado del taxista.
        TaxiService s4 = new TaxiService("TX-2025-0853", hotel, airports.get(0));
        s4.setGuestName("Harold Cueva");
        services.add(s4);

        TaxiService s5 = new TaxiService("TX-2025-0855", hotel, airports.get(1));
        s5.setGuestName("Sofía Ramírez");
        services.add(s5);

        TaxiService s6 = new TaxiService("TX-2025-0856", hotel, airports.get(0));
        s6.setGuestName("Diego Flores");
        s6.assignDriver("Miguel Condori", 0, 4.7f, "Hyundai Accent Gris", "C4F-218", "956112233");
        s6.setStatus(TaxiService.ASIGNADO);
        s6.setEtaMinutes(9);
        services.add(s6);

        TaxiService s7 = new TaxiService("TX-2025-0838", hotel, airports.get(0));
        s7.setGuestName("Camila Torres");
        s7.assignDriver("Rosa Huamán", 0, 4.8f, "Kia Rio Rojo", "A7K-903", "944556677");
        s7.setStatus(TaxiService.FINALIZADO);
        services.add(s7);
        return services;
    }

    /**
     * Drill-down: taxi solicitado por el huésped de UNA reserva puntual.
     * El vínculo es por nombre de huésped (ambos modelos lo comparten).
     * @return el TaxiService del huésped o null si no solicitó taxi.
     */
    public static TaxiService findByGuestName(String guestName) {
        if (guestName == null) return null;
        for (TaxiService t : getHotelServices()) {
            if (guestName.equals(t.getGuestName())) return t;
        }
        return null;
    }

    /** Simula la respuesta de la API REST al asignar un taxista. */
    public static void assignDriver(TaxiService service) {
        service.assignDriver("Carlos Quispe", R.drawable.avatar_driver_carlos, 4.9f,
                "Toyota Yaris Blanco", "V2C-452", "987654321");
    }
}