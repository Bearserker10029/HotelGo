package com.example.hotelgo.model;

public class SuperadminReservation {
    public static final String STATUS_CONFIRMED = "CONFIRMADA";
    public static final String STATUS_PENDING = "PENDIENTE";
    public static final String STATUS_CANCELLED = "CANCELADA";

    private int hotelId;
    private String guestName;
    private String status;
    private String statusCode; // Para el color del punto
    private String reservationCode;
    private String dates;
    private String roomType;

    public SuperadminReservation(int hotelId, String guestName, String status, String statusCode,
                                 String reservationCode, String dates, String roomType) {
        this.hotelId = hotelId;
        this.guestName = guestName;
        this.status = status;
        this.statusCode = statusCode;
        this.reservationCode = reservationCode;
        this.dates = dates;
        this.roomType = roomType;
    }

    public int getHotelId() { return hotelId; }
    public String getGuestName() { return guestName; }
    public String getStatus() { return status; }
    public String getStatusCode() { return statusCode; }
    public String getReservationCode() { return reservationCode; }
    public String getDates() { return dates; }
    public String getRoomType() { return roomType; }
}