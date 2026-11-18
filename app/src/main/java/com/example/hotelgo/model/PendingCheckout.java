package com.example.hotelgo.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Salida de un huésped pendiente de cobro. Si el cliente hizo checkout desde la app,
 * trae su valoración y observaciones; el admin cobra la tarjeta registrada y puede
 * agregar cobros adicionales.
 */
public class PendingCheckout {
    private final int id;
    private final String guestName;
    private final String roomLabel;
    private final String reservationCode;
    private final double stayAmount;
    private final String cardLabel;
    private final boolean fromApp;
    private final int rating;
    private final String observations;
    private final List<ExtraCharge> extraCharges = new ArrayList<>();
    private boolean charged;
    /** Cuándo el cliente hizo el checkout y cuándo el hotel cobró (millis; 0 = no se sabe / aún no). */
    private long createdAt;
    private long chargedAt;
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getChargedAt() { return chargedAt; }
    public void setChargedAt(long chargedAt) { this.chargedAt = chargedAt; }

    public PendingCheckout(int id, String guestName, String roomLabel, String reservationCode, double stayAmount,
                           String cardLabel, boolean fromApp, int rating, String observations) {
        this.id = id;
        this.guestName = guestName;
        this.roomLabel = roomLabel;
        this.reservationCode = reservationCode;
        this.stayAmount = stayAmount;
        this.cardLabel = cardLabel;
        this.fromApp = fromApp;
        this.rating = rating;
        this.observations = observations;
    }

    public double getExtrasTotal() {
        double total = 0;
        for (ExtraCharge c : extraCharges) total += c.getAmount();
        return total;
    }

    public double getTotal() {
        return stayAmount + getExtrasTotal();
    }

    public int getId() { return id; }
    public String getGuestName() { return guestName; }
    public String getRoomLabel() { return roomLabel; }
    public String getReservationCode() { return reservationCode; }
    public double getStayAmount() { return stayAmount; }
    public String getCardLabel() { return cardLabel; }
    public boolean isFromApp() { return fromApp; }
    public int getRating() { return rating; }
    public String getObservations() { return observations; }
    public List<ExtraCharge> getExtraCharges() { return extraCharges; }
    public boolean isCharged() { return charged; }
    public void setCharged(boolean charged) { this.charged = charged; }
}
