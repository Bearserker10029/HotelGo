package com.example.hotelgo.data;

import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Configuración de taxi publicada por el hotel y servicios obtenidos de la API. */
public final class TaxiRepository {
    private TaxiRepository() {}
    public static double getMinAmount(int hotelId) {
        Hotel hotel = HotelRepository.findById(hotelId);
        return hotel != null ? hotel.getTaxiMinAmount() : 0;
    }

    /**
     * ¿El hotel registró dónde está? Sin coordenadas no se pueden calcular los aeropuertos y sin dirección la API de
     * taxis rechaza el pedido (los exige), así que el checkout no debe ofrecer el taxi ni la pantalla de solicitud
     * dejar pedirlo.
     */
    public static boolean hasLocation(Hotel hotel) {
        return hotel != null
                && !(hotel.getLatitude() == 0 && hotel.getLongitude() == 0)
                && !hotel.getAddress().trim().isEmpty();
    }
    /** Distancia máxima (en línea recta) para ofrecer un aeropuerto como destino del traslado. */
    static final double MAX_AIRPORT_KM = 250; // Paracas→Lima (~220 km) entra; Cusco→Juliaca (~290 km) no
    /** Velocidad promedio supuesta para estimar la duración del traslado (la misma de ViajeMapper). */
    private static final double AVERAGE_KMH = 25.0;

    /** Aeropuertos del Perú que se ofrecen como destino: {código, nombre}. Las coordenadas están en Airport. */
    private static final String[][] AIRPORTS = {
            {"CUZ", "Aeropuerto Internacional Alejandro Velasco Astete"},
            {"AICC", "Aeropuerto Internacional de Chinchero"},
            {"LIM", "Aeropuerto Internacional Jorge Chávez"},
            {"TYL", "Aeropuerto de Talara Capitán Víctor Montes"},
            {"TBP", "Aeropuerto de Tumbes Pedro Canga"},
            {"JUL", "Aeropuerto Internacional Inca Manco Cápac"},
            {"PIO", "Aeropuerto de Pisco Capitán Renán Elías Olivera"},
            {"AQP", "Aeropuerto Internacional Rodríguez Ballón"},
            {"PEM", "Aeropuerto Internacional Padre Aldamiz"},
    };

    private static final java.security.SecureRandom random = new java.security.SecureRandom();

    static String newTaxiCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder("TX-");
        for (int i = 0; i < 6; i++) sb.append(chars.charAt(random.nextInt(chars.length())));
        return sb.toString();
    }

    /** Código IATA del aeropuerto a partir del nombre que guarda la API ("" si no se reconoce). */
    public static String airportCodeForName(String name) {
        if (name == null) return "";
        for (String[] a : AIRPORTS) if (a[1].equalsIgnoreCase(name.trim())) return a[0];
        return "";
    }

    /** Aeropuertos cercanos al hotel, del más cercano al más lejano. */
    public static List<Airport> getAirports(int hotelId) {
        Hotel hotel = HotelRepository.findById(hotelId);
        if (hotel == null) return new ArrayList<>();
        return airportsNear(hotel.getLatitude(), hotel.getLongitude());
    }

    /**
     * Los aeropuertos a menos de {@link #MAX_AIRPORT_KM}, ordenados por distancia. Si ninguno está tan cerca,
     * devuelve solo el más cercano. Sin ubicación del hotel (0, 0) no se puede calcular y devuelve vacío.
     */
    static List<Airport> airportsNear(double lat, double lng) {
        List<Airport> result = new ArrayList<>();
        if (lat == 0 && lng == 0) return result;
        List<Airport> all = new ArrayList<>();
        List<Double> distances = new ArrayList<>();
        for (int i = 0; i < AIRPORTS.length; i++) {
            Airport probe = new Airport(i + 1, AIRPORTS[i][1], AIRPORTS[i][0], "");
            double km = distanceKm(lat, lng, probe.getLatitude(), probe.getLongitude());
            int minutes = (int) Math.max(5, Math.round(km / AVERAGE_KMH * 60));
            all.add(new Airport(i + 1, AIRPORTS[i][1], AIRPORTS[i][0],
                    String.format(Locale.US, "%.0f km • %s", Math.max(1.0, km), duration(minutes))));
            distances.add(km);
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) order.add(i);
        order.sort((a, b) -> Double.compare(distances.get(a), distances.get(b)));
        for (int i : order) if (distances.get(i) <= MAX_AIRPORT_KM) result.add(all.get(i));
        if (result.isEmpty()) result.add(all.get(order.get(0)));
        return result;
    }

    private static String duration(int minutes) {
        if (minutes < 60) return minutes + " min";
        int h = minutes / 60, m = minutes % 60;
        return m == 0 ? h + " h" : h + " h " + m + " min";
    }

    /** Distancia en línea recta (fórmula de haversine). */
    static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1), dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
    public static TaxiService newService(Hotel hotel, Airport airport) {
        return newService(hotel, airport, null);
    }

    /**
     * El servicio usa el código de la reserva (HG-...): así cliente, hotel, taxista y la API hablan del mismo
     * código. Sin reserva se genera uno TX aleatorio (antes salía de la hora y se repetía cada ~2.7 horas).
     */
    public static TaxiService newService(Hotel hotel, Airport airport, String reservationCode) {
        String code = reservationCode != null && !reservationCode.isEmpty() ? reservationCode : newTaxiCode();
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
