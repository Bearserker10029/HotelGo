package com.example.hotelgo.network.dto;

/** Una calificación recibida por el taxista (GET api/taxistas/{id}/calificaciones). */
public class CalificacionDto {
    public Long id;
    public Integer puntuacion;
    public String comentario;
    /** Fecha ISO, por ejemplo 2026-12-12T15:04:05.123456. */
    public String fecha;
    /** Código del servicio o de la reserva que originó la calificación. */
    public String referenciaServicio;
}
