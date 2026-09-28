package com.example.hotelgo.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Reservation {
    public static final String PENDING = "Pending";
    public static final String CONFIRMED = "Confirmed";
    public static final String COMPLETED = "Completed";
    public static final String CANCELLED = "Cancelled";

    private static final String[] DAYS = {"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"};
    private static final String[] MONTHS = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};

    private int id;
    private int hotelId;
    private int roomId;
    private String guests;
    private String status;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private String code;

    public Reservation(int id, int hotelId, int roomId, String guests, String status,
                       LocalDate checkIn, LocalDate checkOut, String code) {
        this.id = id;
        this.hotelId = hotelId;
        this.roomId = roomId;
        this.guests = guests;
        this.status = status;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.code = code;
    }

    /** Reserva activa: desde la confirmación hasta el checkout (habilita chat y checkout). */
    public boolean isActive() {
        return PENDING.equals(status) || CONFIRMED.equals(status);
    }

    /** El checkout solo es posible una vez iniciada la estadía. */
    public boolean canCheckout() {
        return CONFIRMED.equals(status) && !LocalDate.now().isBefore(checkIn);
    }

    public boolean overlaps(LocalDate otherCheckIn, LocalDate otherCheckOut) {
        return otherCheckIn.isBefore(checkOut) && otherCheckOut.isAfter(checkIn);
    }

    public int getNights() {
        return (int) ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public String getStatusLabel() {
        switch (status) {
            case PENDING: return "Pendiente";
            case COMPLETED: return "Completada";
            case CANCELLED: return "Cancelada";
            default: return "Confirmada";
        }
    }

    /** Ej. "23 – 26 Sep 2026" o "30 Sep – 2 Oct 2026". */
    public String getDateRange() {
        return formatRange(checkIn, checkOut);
    }

    public static String formatRange(LocalDate from, LocalDate to) {
        String start = from.getMonth() == to.getMonth() && from.getYear() == to.getYear()
                ? String.valueOf(from.getDayOfMonth())
                : from.getDayOfMonth() + " " + MONTHS[from.getMonthValue() - 1];
        return start + " – " + to.getDayOfMonth() + " " + MONTHS[to.getMonthValue() - 1] + " " + to.getYear();
    }

    /** Ej. "23 Sep". */
    public static String formatShort(LocalDate date) {
        return date.getDayOfMonth() + " " + MONTHS[date.getMonthValue() - 1];
    }

    /** Ej. "Mié, 23 Sep 2026". */
    public static String formatLong(LocalDate date) {
        return DAYS[date.getDayOfWeek().getValue() - 1] + ", " + date.getDayOfMonth() + " "
                + MONTHS[date.getMonthValue() - 1] + " " + date.getYear();
    }

    public int getId() { return id; }
    public int getHotelId() { return hotelId; }
    public int getRoomId() { return roomId; }
    public String getGuests() { return guests; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getCheckInDate() { return checkIn; }
    public LocalDate getCheckOutDate() { return checkOut; }
    public String getCheckIn() { return formatLong(checkIn); }
    public String getCheckOut() { return formatLong(checkOut); }
    public String getCode() { return code; }
}
