package com.example.hotelgo.model;

/**
 * Huésped pendiente de check-in o check-out en la pantalla de control diario.
 * tipo: "checkin" | "checkout"
 */
public class CheckinGuest {

    public static final String TIPO_CHECKIN = "checkin";
    public static final String TIPO_CHECKOUT = "checkout";

    private final int id;
    private final String nombre;
    private final String detalle;
    private final String tipo;
    private boolean registrado;

    public CheckinGuest(int id, String nombre, String detalle, String tipo) {
        this.id = id;
        this.nombre = nombre;
        this.detalle = detalle;
        this.tipo = tipo;
        this.registrado = false;
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDetalle() { return detalle; }
    public String getTipo() { return tipo; }
    public boolean isRegistrado() { return registrado; }

    public void marcarRegistrado() { this.registrado = true; }
}
