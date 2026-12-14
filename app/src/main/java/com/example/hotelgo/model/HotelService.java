package com.example.hotelgo.model;

import java.util.ArrayList;
import java.util.List;

/** Servicio que ofrece el hotel (wifi, desayuno, spa…), gratuito o con costo. */
public class HotelService {

    /** Traslado aeropuerto → hotel. */
    public static final String TIPO_LLEGADA = "LLEGADA";
    /** Traslado hotel → aeropuerto. */
    public static final String TIPO_SALIDA = "SALIDA";

    private final int id;
    private String name;
    private String description;
    private double price;
    /** Clave del ícono que eligió el admin (ver ServiceIcon); null en servicios antiguos. */
    private String iconKey;
    private boolean paid;
    /** null o true = disponible para el cliente; false = el admin lo deshabilitó. */
    private Boolean disponible;
    // transient: Gson no lo guarda en el caché; los ids de R.drawable cambian entre compilaciones
    private transient int iconRes;
    private final List<String> imageUris = new ArrayList<>();

    // Veces que se consumió: base del reporte de ingresos por servicios adicionales
    private final int timesUsed;

    // Constructor sin args para la deserialización con Gson (caché local Lab 5)
    private HotelService() {
        this.id = 0;
        this.iconRes = 0;
        this.timesUsed = 0;
    }

    public HotelService(int id, String name, String description, double price, boolean paid, int iconRes, int timesUsed) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.paid = paid;
        this.iconRes = iconRes;
        this.timesUsed = timesUsed;
    }

    public double getRevenue() {
        return paid ? price * timesUsed : 0;
    }

    // Solo para entradas que la app arma sola (los traslados): texto de la etiqueta en vez del precio
    private transient String badge;
    public String getBadge() { return badge; }
    public void setBadge(String value) { badge = value; }

    public int getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }
    /** El ícono decide el traslado: "Traslado" trae al hotel y "Aeropuerto" lleva al aeropuerto. */
    public static String tipoDeIcono(String iconKey) {
        if ("taxi".equals(iconKey)) return TIPO_LLEGADA;
        return "plane".equals(iconKey) ? TIPO_SALIDA : null;
    }
    /** {@link #TIPO_LLEGADA}/{@link #TIPO_SALIDA}, o null si es un servicio normal. */
    public String getTipo() {
        return tipoDe(iconKey != null && !iconKey.isEmpty() ? iconKey : ServiceIcon.suggestKey(name), name);
    }
    /** Como {@link #tipoDeIcono}, pero el estacionamiento no es un traslado aunque use el ícono del auto. */
    public static String tipoDe(String iconKey, String name) {
        String value = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        if (value.contains("estacionamiento") || value.contains("cochera") || value.contains("parking")) return null;
        return tipoDeIcono(iconKey);
    }

    public boolean isTransfer() { return getTipo() != null; }
    /** Un servicio sin el campo nuevo cuenta como disponible. */
    public boolean isAvailable() { return !Boolean.FALSE.equals(disponible); }
    public void setAvailable(boolean available) { this.disponible = available; }
    public String getIconKey() { return iconKey; }
    public void setIconKey(String iconKey) {
        this.iconKey = iconKey;
        this.iconRes = ServiceIcon.drawableFor(iconKey, name);
    }
    public int getIconRes() { return iconRes; }
    public void setIconRes(int iconRes) { this.iconRes = iconRes; }
    public List<String> getImageUris() { return imageUris; }
    public int getTimesUsed() { return timesUsed; }
}
