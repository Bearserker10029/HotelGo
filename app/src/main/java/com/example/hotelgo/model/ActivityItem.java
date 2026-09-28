package com.example.hotelgo.model;

/**
 * Actividad reciente mostrada en el dashboard del admin.
 * tipo: "reserva" | "checkin" | "cancel" — define color del badge.
 */
public class ActivityItem {

    public static final String TIPO_RESERVA = "reserva";
    public static final String TIPO_CHECKIN = "checkin";
    public static final String TIPO_CANCEL = "cancel";

    private final String tipo;
    private final String tituloBadge;
    private final String descripcion;
    private final String tiempo;

    public ActivityItem(String tipo, String tituloBadge, String descripcion, String tiempo) {
        this.tipo = tipo;
        this.tituloBadge = tituloBadge;
        this.descripcion = descripcion;
        this.tiempo = tiempo;
    }

    public String getTipo() { return tipo; }
    public String getTituloBadge() { return tituloBadge; }
    public String getDescripcion() { return descripcion; }
    public String getTiempo() { return tiempo; }
}
