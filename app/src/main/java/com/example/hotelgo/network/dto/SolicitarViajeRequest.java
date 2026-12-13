package com.example.hotelgo.network.dto;

public class SolicitarViajeRequest {
    public String codigoReserva;
    public String pasajero;
    /** Id del hotel en Firestore: con él la API entrega al administrador de ese hotel solo sus servicios. */
    public Long hotelId;
    public String hotelNombre;
    public String hotelDireccion;
    public double origenLatitud;
    public double origenLongitud;
    public String aeropuerto;
    /** Opcionales. */
    public Double destinoLatitud;
    public Double destinoLongitud;
    public String notas;
    public String fechaHoraProgramada;
    public String pasajeroFotoUrl;
    public Integer cantidadPasajeros;
    public Integer cantidadNinos;
    public Integer cantidadMascotas;
    public String sentido;
    public Boolean requiereAccesible;
}
