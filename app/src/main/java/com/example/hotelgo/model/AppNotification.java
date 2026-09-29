package com.example.hotelgo.model;

public class AppNotification {
    public static final String CHARGE = "CHARGE";
    public static final String EXTRA_CHARGE = "EXTRA_CHARGE";
    public static final String RESERVATION = "RESERVATION";
    public static final String TAXI = "TAXI";
    public static final String CHAT = "CHAT";

    private int id;
    private String type;
    private String title;
    private String message;
    private String time;
    private boolean read;
    private String reservationCode; // para abrir el chat de la reserva correcta (null si no aplica)

    public AppNotification(int id, String type, String title, String message, String time, boolean read) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.message = message;
        this.time = time;
        this.read = read;
    }

    public int getId() { return id; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getTime() { return time; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public String getReservationCode() { return reservationCode; }

    /** Vincula la notificación a una reserva (p. ej. un mensaje del chat de esa reserva). */
    public AppNotification forReservation(String code) {
        this.reservationCode = code;
        return this;
    }
}
