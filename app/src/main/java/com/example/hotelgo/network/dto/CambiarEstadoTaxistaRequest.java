package com.example.hotelgo.network.dto;

/** Cuerpo de PATCH /api/taxistas/{id}/estado: solo el superadmin; los valores son HABILITADO o DESHABILITADO. */
public class CambiarEstadoTaxistaRequest {
    public String estado;

    public CambiarEstadoTaxistaRequest(String estado) {
        this.estado = estado;
    }
}
