package com.example.hotelgo.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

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
    private double total;
    /** Momento (ms) en que el hotel registró el check-in al escanear el QR del cliente; 0 si aún no. */
    private long checkinEn;
    /** Quiénes viajan, para rellenar el pedido de taxi. Las reservas antiguas quedan en 0 / false. */
    private int children;
    private int pets;
    private boolean accessibleNeeded;
    private final List<String> additionalServices = new ArrayList<>();
    /** Habitaciones de la reserva (una o varias del mismo hotel). Vacío = solo {@code roomId}. */
    private final List<Integer> roomIds = new ArrayList<>();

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

    public int getChildren() { return children; }
    public int getPets() { return pets; }
    public boolean isAccessibleNeeded() { return accessibleNeeded; }
    public void setParty(int children, int pets, boolean accessibleNeeded) {
        this.children = children;
        this.pets = pets;
        this.accessibleNeeded = accessibleNeeded;
    }

    public boolean isActive() { return PENDING.equals(status) || CONFIRMED.equals(status); }
    public long getCheckinEn() { return checkinEn; }
    public void setCheckinEn(long checkinEn) { this.checkinEn = checkinEn; }
    public boolean isCheckedIn() { return checkinEn > 0; }
    /**
     * Checkout solo con la reserva confirmada (ni pendiente, ni cancelada, ni ya completada), la fecha de
     * entrada alcanzada y recepción ya registró el check-in (QR). Antes no exigía el check-in: un cliente
     * podía hacer checkout sin haberse hospedado nunca.
     */
    public boolean canCheckout() {
        return CONFIRMED.equals(status) && !LocalDate.now().isBefore(checkIn) && isCheckedIn();
    }
    public boolean overlaps(LocalDate otherCheckIn, LocalDate otherCheckOut) {
        return otherCheckIn.isBefore(checkOut) && otherCheckOut.isAfter(checkIn);
    }
    public int getNights() { return (int) ChronoUnit.DAYS.between(checkIn, checkOut); }
    public String getStatusLabel() {
        if (PENDING.equals(status)) return "Pendiente";
        if (COMPLETED.equals(status)) return "Completada";
        if (CANCELLED.equals(status)) return "Cancelada";
        return "Confirmada";
    }
    public String getDateRange() { return formatRange(checkIn, checkOut); }
    public static String formatRange(LocalDate from, LocalDate to) {
        String start = from.getMonth() == to.getMonth() && from.getYear() == to.getYear()
                ? String.valueOf(from.getDayOfMonth())
                : from.getDayOfMonth() + " " + MONTHS[from.getMonthValue() - 1];
        return start + " – " + to.getDayOfMonth() + " " + MONTHS[to.getMonthValue() - 1] + " " + to.getYear();
    }
    public static String formatShort(LocalDate date) {
        return date.getDayOfMonth() + " " + MONTHS[date.getMonthValue() - 1];
    }
    public static String formatLong(LocalDate date) {
        return DAYS[date.getDayOfWeek().getValue() - 1] + ", " + date.getDayOfMonth() + " "
                + MONTHS[date.getMonthValue() - 1] + " " + date.getYear();
    }
    public int getId() { return id; }
    public int getHotelId() { return hotelId; }
    public int getRoomId() { return roomId; }
    /** Todas las habitaciones de la reserva; la primera es {@link #getRoomId()}. */
    public List<Integer> getRoomIds() {
        if (roomIds.isEmpty()) return new ArrayList<>(java.util.Collections.singletonList(roomId));
        return new ArrayList<>(roomIds);
    }
    public void setRoomIds(List<Integer> ids) {
        roomIds.clear();
        if (ids == null || ids.isEmpty()) return;
        roomIds.addAll(ids);
        roomId = ids.get(0);
    }
    public String getGuests() { return guests; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getCheckInDate() { return checkIn; }
    public LocalDate getCheckOutDate() { return checkOut; }
    /** El hotel (Firestore, fuente de verdad) puede cambiar las fechas de una reserva ya creada. */
    public void setDates(LocalDate checkIn, LocalDate checkOut) {
        this.checkIn = checkIn;
        this.checkOut = checkOut;
    }
    public String getCheckIn() { return formatLong(checkIn); }
    public String getCheckOut() { return formatLong(checkOut); }
    public String getCode() { return code; }
    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }
    public List<String> getAdditionalServices() { return new ArrayList<>(additionalServices); }
    public void setAdditionalServices(List<String> services) {
        additionalServices.clear();
        if (services != null) additionalServices.addAll(services);
    }
    public boolean hasTaxi() {
        for (String service : additionalServices) {
            if (service != null && service.toLowerCase(java.util.Locale.ROOT).contains("taxi")) return true;
        }
        return false;
    }
}
