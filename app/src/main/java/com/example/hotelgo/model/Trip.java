package com.example.hotelgo.model;

public class Trip {
    private String pasajero;
    private String ref;
    private String origen;
    private String destino;
    private String precio;
    private String distancia;
    private String tiempo;

    public Trip(String pasajero, String ref, String origen, String destino, String precio, String distancia, String tiempo) {
        this.pasajero = pasajero;
        this.ref = ref;
        this.origen = origen;
        this.destino = destino;
        this.precio = precio;
        this.distancia = distancia;
        this.tiempo = tiempo;
    }

    public String getPasajero() { return pasajero; }
    public String getRef() { return ref; }
    public String getOrigen() { return origen; }
    public String getDestino() { return destino; }
    public String getPrecio() { return precio; }
    public String getDistancia() { return distancia; }
    public String getTiempo() { return tiempo; }
}
