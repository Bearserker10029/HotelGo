package com.example.hotelgo.model;

/** Cobro adicional al checkout (p. ej. daños). Siempre registra monto, motivo y observación. */
public class ExtraCharge {
    private final double amount;
    private final String reason;
    private final String observation;

    public ExtraCharge(double amount, String reason, String observation) {
        this.amount = amount;
        this.reason = reason;
        this.observation = observation;
    }

    public double getAmount() { return amount; }
    public String getReason() { return reason; }
    public String getObservation() { return observation; }
}
