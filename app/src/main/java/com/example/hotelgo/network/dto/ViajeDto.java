package com.example.hotelgo.network.dto;

/** Respuesta de la API para un servicio de taxi. Las fechas llegan como texto ISO-8601. */
public class ViajeDto {
    public Long id;
    public String codigoReserva;
    public String pasajero;
    public String hotelNombre;
    public String hotelDireccion;
    public Double origenLatitud;
    public Double origenLongitud;
    public String aeropuerto;
    public Double destinoLatitud;
    public Double destinoLongitud;
    public String notas;
    /** SOLICITADO, ASIGNADO, EN_CAMINO, EN_TRASLADO, FINALIZADO o CANCELADO. */
    public String estado;
    /** Solo viene en la respuesta de POST /api/viajes. */
    public String codigoQr;
    public TaxistaDto conductor;
    public Ubicacion ubicacion;
    public String fechaSolicitud;
    public String fechaAsignacion;
    public String fechaFinalizacion;

    public static class Ubicacion {
        public Double latitud;
        public Double longitud;
        public String actualizada;
    }
}
