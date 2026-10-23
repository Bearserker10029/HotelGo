package com.example.hotelgo.model;

import java.util.HashMap;
import java.util.Map;

public class Airport {

    /**
     * Coordenadas {latitud, longitud} por código IATA/OACI. Valores aproximados para dibujar el mapa.
     * TODO(Lab6-Firebase): pasarán a ser un campo del aeropuerto en la base de datos.
     */
    private static final Map<String, double[]> COORDINATES = new HashMap<>();

    static {
        COORDINATES.put("CUZ", new double[]{-13.5357, -71.9388});   // Velasco Astete, Cusco
        COORDINATES.put("AICC", new double[]{-13.4469, -72.0493});  // Chinchero (aprox.)
        COORDINATES.put("LIM", new double[]{-12.0219, -77.1143});   // Jorge Chávez, Lima
        COORDINATES.put("TYL", new double[]{-4.5764, -81.2542});    // Talara
        COORDINATES.put("TBP", new double[]{-3.5528, -80.3814});    // Tumbes
        COORDINATES.put("JUL", new double[]{-15.4671, -70.1581});   // Inca Manco Cápac, Juliaca
        COORDINATES.put("PIO", new double[]{-13.7449, -76.2203});   // Pisco
        COORDINATES.put("AQP", new double[]{-16.3411, -71.5831});   // Rodríguez Ballón, Arequipa
        COORDINATES.put("PEM", new double[]{-12.6136, -69.2286});   // Padre Aldamiz, Puerto Maldonado
    }

    private int id;
    private String name;
    private String code;
    private String distance;

    public Airport(int id, String name, String code, String distance) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.distance = distance;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public String getDistance() { return distance; }

    public boolean hasLocation() {
        return COORDINATES.containsKey(code);
    }

    public double getLatitude() {
        double[] c = COORDINATES.get(code);
        return c != null ? c[0] : 0;
    }

    public double getLongitude() {
        double[] c = COORDINATES.get(code);
        return c != null ? c[1] : 0;
    }
}
