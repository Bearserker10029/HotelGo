package com.example.hotelgo.network.dto;

public class SolicitarViajeRequest {
    public String codigoReserva;
    public String pasajero;
    public String hotelNombre;
    public String hotelDireccion;
    public double origenLatitud;
    public double origenLongitud;
    public String aeropuerto;
    /** Opcionales. */
    public Double destinoLatitud;
    public Double destinoLongitud;
    public String notas;
}
