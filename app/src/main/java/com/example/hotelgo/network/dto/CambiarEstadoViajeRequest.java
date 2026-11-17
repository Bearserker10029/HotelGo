package com.example.hotelgo.network.dto;

public class CambiarEstadoViajeRequest {
    public Long taxistaId;
    /** EN_CAMINO o EN_TRASLADO. */
    public String estado;

    public CambiarEstadoViajeRequest(String estado) {
        this(null, estado);
    }

    public CambiarEstadoViajeRequest(Long taxistaId, String estado) {
        this.taxistaId = taxistaId;
        this.estado = estado;
    }
}
