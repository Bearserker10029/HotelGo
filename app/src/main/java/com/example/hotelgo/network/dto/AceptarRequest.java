package com.example.hotelgo.network.dto;

/** taxistaId puede ir null: el servidor lo deduce del token de Firebase. */
public class AceptarRequest {
    public Long taxistaId;

    public AceptarRequest() {
        this(null);
    }

    public AceptarRequest(Long taxistaId) {
        this.taxistaId = taxistaId;
    }
}
