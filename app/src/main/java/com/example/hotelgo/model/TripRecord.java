package com.example.hotelgo.model;

/** Viaje ya realizado por el taxista, para su historial. */
public class TripRecord {
    private final String code;
    private final String route;
    private final String date;
    private final double amount;

    public TripRecord(String code, String route, String date, double amount) {
        this.code = code;
        this.route = route;
        this.date = date;
        this.amount = amount;
    }

    public String getCode() { return code; }
    public String getRoute() { return route; }
    public String getDate() { return date; }
    public double getAmount() { return amount; }
}
