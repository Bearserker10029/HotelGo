package com.example.hotelgo.network.dto;

public class UbicacionRequest {
    public Long taxistaId;
    public double latitud;
    public double longitud;

    public UbicacionRequest(double latitud, double longitud) {
        this(null, latitud, longitud);
    }

    public UbicacionRequest(Long taxistaId, double latitud, double longitud) {
        this.taxistaId = taxistaId;
        this.latitud = latitud;
        this.longitud = longitud;
    }
}
