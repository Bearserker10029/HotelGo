package com.example.hotelgo.model;

/** Un paso del estado del servicio de taxi (SOLICITADO, ASIGNADO, …) con su descripción. */
public class TaxiStep {

    private final String title;
    private final String description;

    public TaxiStep(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() { return title; }
    public String getDescription() { return description; }
}
