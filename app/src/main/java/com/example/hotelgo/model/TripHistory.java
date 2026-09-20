package com.example.hotelgo.model;

public class TripHistory {
    private String ruta;
    private String fecha;
    private String monto;

    public TripHistory(String ruta, String fecha, String monto) {
        this.ruta = ruta;
        this.fecha = fecha;
        this.monto = monto;
    }

    public String getRuta() { return ruta; }
    public String getFecha() { return fecha; }
    public String getMonto() { return monto; }
}
