package com.example.hotelgo.model;

/**
 * Servicio de taxi gratuito hotel → aeropuerto. Los datos del taxista vendrán
 * de la API REST de gestión de taxistas; por ahora son estáticos.
 */
public class TaxiService {
    public static final String SOLICITADO = "SOLICITADO";
    public static final String ASIGNADO = "ASIGNADO";
    public static final String EN_CAMINO = "EN CAMINO";
    public static final String EN_TRASLADO = "EN TRASLADO";
    public static final String FINALIZADO = "FINALIZADO";

    public static final String[] STATES = {SOLICITADO, ASIGNADO, EN_CAMINO, EN_TRASLADO, FINALIZADO};

    private String code;
    private Hotel hotel;
    private Airport airport;
    private String status;
    private String guestName;

    // Datos del taxista (null hasta que se asigna)
    private String driverName;
    private int driverPhotoRes;
    private float driverRating;
    private String vehicle;
    private String plate;
    private String driverPhone;
    private int etaMinutes;

    public TaxiService(String code, Hotel hotel, Airport airport) {
        this.code = code;
        this.hotel = hotel;
        this.airport = airport;
        this.status = SOLICITADO;
    }

    public void assignDriver(String name, int photoRes, float rating, String vehicle, String plate, String phone) {
        this.driverName = name;
        this.driverPhotoRes = photoRes;
        this.driverRating = rating;
        this.vehicle = vehicle;
        this.plate = plate;
        this.driverPhone = phone;
    }

    public int getStep() {
        for (int i = 0; i < STATES.length; i++) {
            if (STATES[i].equals(status)) return i;
        }
        return 0;
    }

    public boolean hasDriver() { return driverName != null; }

    public String getCode() { return code; }
    public Hotel getHotel() { return hotel; }
    public String getGuestName() { return guestName; }
    public void setGuestName(String guestName) { this.guestName = guestName; }
    public Airport getAirport() { return airport; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDriverName() { return driverName; }
    public int getDriverPhotoRes() { return driverPhotoRes; }
    public float getDriverRating() { return driverRating; }
    public String getVehicle() { return vehicle; }
    public String getPlate() { return plate; }
    public String getDriverPhone() { return driverPhone; }
    public int getEtaMinutes() { return etaMinutes; }
    public void setEtaMinutes(int etaMinutes) { this.etaMinutes = etaMinutes; }
}
