package com.example.hotelgo.model;

/**
 * Servicio de taxi gratuito hotel → aeropuerto. El estado y los datos del taxista los entrega la API REST
 * de gestión de taxistas (ver {@code ViajeMapper}); los servicios de ejemplo del admin siguen siendo estáticos.
 */
public class TaxiService {
    public static final String SOLICITADO = "SOLICITADO";
    public static final String ASIGNADO = "ASIGNADO";
    public static final String EN_CAMINO = "EN CAMINO";
    public static final String EN_TRASLADO = "EN TRASLADO";
    public static final String FINALIZADO = "FINALIZADO";
    /** Fuera de la línea de tiempo: el huésped canceló antes de que el taxista saliera. */
    public static final String CANCELADO = "CANCELADO";

    public static final String[] STATES = {SOLICITADO, ASIGNADO, EN_CAMINO, EN_TRASLADO, FINALIZADO};

    private String code;
    private Hotel hotel;
    private Airport airport;
    private String status;
    private String guestName;

    // Datos de la API (null hasta que el servidor responde)
    private Long serverId;
    private String qrCode;

    // Datos del taxista (null hasta que se asigna)
    private Long driverId;
    private String driverName;
    private int driverPhotoRes;
    private String driverPhotoUrl;
    private float driverRating;
    private String vehicle;
    private String plate;
    private String driverPhone;
    private int etaMinutes;

    // Última ubicación real del taxista reportada por su app (null si aún no reporta)
    private Double taxiLatitude;
    private Double taxiLongitude;
    private String scheduledAt;
    private String guestPhotoUrl;
    private int passengerCount = 1;
    private int childrenCount;
    private int petsCount;
    private double amount;
    /** true = llegada (aeropuerto → hotel); false = salida (hotel → aeropuerto). */
    private boolean pickup;
    private boolean accessibleRequired;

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

    public boolean hasTaxiLocation() { return taxiLatitude != null && taxiLongitude != null; }

    public String getCode() { return code; }
    public Hotel getHotel() { return hotel; }
    public String getGuestName() { return guestName; }
    public void setGuestName(String guestName) { this.guestName = guestName; }
    public Airport getAirport() { return airport; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getServerId() { return serverId; }
    public void setServerId(Long serverId) { this.serverId = serverId; }
    public String getQrCode() { return qrCode; }
    public void setQrCode(String qrCode) { this.qrCode = qrCode; }
    public Long getDriverId() { return driverId; }
    public void setDriverId(Long driverId) { this.driverId = driverId; }
    public String getDriverName() { return driverName; }
    public int getDriverPhotoRes() { return driverPhotoRes; }
    public String getDriverPhotoUrl() { return driverPhotoUrl; }
    public void setDriverPhotoUrl(String driverPhotoUrl) { this.driverPhotoUrl = driverPhotoUrl; }
    public float getDriverRating() { return driverRating; }
    public String getVehicle() { return vehicle; }
    public String getPlate() { return plate; }
    public String getDriverPhone() { return driverPhone; }
    public int getEtaMinutes() { return etaMinutes; }
    public void setEtaMinutes(int etaMinutes) { this.etaMinutes = etaMinutes; }
    public Double getTaxiLatitude() { return taxiLatitude; }
    public Double getTaxiLongitude() { return taxiLongitude; }
    public void setTaxiLocation(Double latitude, Double longitude) {
        this.taxiLatitude = latitude;
        this.taxiLongitude = longitude;
    }

    public String getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(String value) { scheduledAt = value; }
    public String getGuestPhotoUrl() { return guestPhotoUrl; }
    public void setGuestPhotoUrl(String value) { guestPhotoUrl = value; }
    public int getPassengerCount() { return passengerCount; }
    public void setPassengerCount(int value) { passengerCount = Math.max(1, value); }
    public int getChildrenCount() { return childrenCount; }
    public void setChildrenCount(int value) { childrenCount = Math.max(0, value); }
    public int getPetsCount() { return petsCount; }
    public void setPetsCount(int value) { petsCount = Math.max(0, value); }
    public double getAmount() { return amount; }
    public void setAmount(double value) { amount = Math.max(0, value); }
    public boolean isPickup() { return pickup; }
    public void setPickup(boolean value) { pickup = value; }
    public boolean isAccessibleRequired() { return accessibleRequired; }
    public void setAccessibleRequired(boolean value) { accessibleRequired = value; }
    public String originName() { return pickup ? airport.getName() : hotel.getName(); }
    public String destinationName() { return pickup ? hotel.getName() : airport.getName(); }
    public String directionLabel() { return pickup ? "Llegada: aeropuerto → hotel" : "Salida: hotel → aeropuerto"; }
    /** La API permite una calificación por referencia: la llegada y la salida de una reserva van aparte. */
    public String ratingReference() { return pickup ? code + "-IDA" : code; }
    public String partyLabel() {
        String value = passengerCount + (passengerCount == 1 ? " pasajero" : " pasajeros");
        if (childrenCount > 0) value += " • " + childrenCount + (childrenCount == 1 ? " niño" : " niños");
        value += petsCount > 0 ? " • " + petsCount + (petsCount == 1 ? " mascota" : " mascotas") : " • Sin mascotas";
        if (accessibleRequired) value += " • Requiere vehículo accesible";
        return value;
    }

    /** Limpia los datos del taxista (el servidor devolvió el servicio sin conductor). */
    public void clearDriver() {
        driverId = null;
        driverName = null;
        driverPhotoUrl = null;
        driverPhotoRes = 0;
        driverRating = 0;
        vehicle = null;
        plate = null;
        driverPhone = null;
        taxiLatitude = null;
        taxiLongitude = null;
    }
}
