package com.example.hotelgo.network.dto;

public class FinalizarRequest {
    public Long taxistaId;
    /** Codigo leido del QR del cliente. */
    public String codigoQr;

    public FinalizarRequest(String codigoQr) {
        this(null, codigoQr);
    }

    public FinalizarRequest(Long taxistaId, String codigoQr) {
        this.taxistaId = taxistaId;
        this.codigoQr = codigoQr;
    }
}
