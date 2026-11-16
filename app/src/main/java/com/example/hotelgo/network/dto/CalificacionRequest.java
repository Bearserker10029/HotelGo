package com.example.hotelgo.network.dto;

public class CalificacionRequest {
    /** 1 a 5. */
    public int puntuacion;
    public String comentario;
    public String referenciaServicio;

    public CalificacionRequest(int puntuacion, String comentario, String referenciaServicio) {
        this.puntuacion = puntuacion;
        this.comentario = comentario;
        this.referenciaServicio = referenciaServicio;
    }
}
