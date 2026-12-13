package com.example.hotelgo.data;

import com.example.hotelgo.model.Hotel;
import java.util.List;
import java.util.Locale;

/**
 * Cuánto paga el huésped por un traslado y cómo queda anotado en su reserva. Es gratis si el hotel regala ese
 * trayecto y la reserva llega al monto mínimo; si no, se ofrece pagado al precio que fije el hotel.
 */
public final class Traslado {
    public static final double NO_DISPONIBLE = -1;

    private Traslado() {}

    /** @return 0 si es gratis, el precio si es pagado, o {@link #NO_DISPONIBLE}. */
    public static double costo(Hotel hotel, double totalReserva, boolean llegada) {
        boolean regalado = llegada ? hotel.isTaxiIda() : hotel.isTaxiVuelta();
        if (regalado && totalReserva >= hotel.getTaxiMinAmount()) return 0;
        return hotel.getTaxiPrice() > 0 ? hotel.getTaxiPrice() : NO_DISPONIBLE;
    }

    private static String prefijo(boolean llegada) {
        return llegada ? "Traslado de llegada (S/ " : "Traslado de salida (S/ ";
    }

    /** La línea que se anota en la reserva; lleva el precio para poder descontarlo si se cancela. */
    public static String linea(boolean llegada, double precio) {
        return prefijo(llegada) + String.format(Locale.US, "%.2f", precio) + ")";
    }

    /** La línea de ese trayecto ya cobrado, o null. */
    public static String cobrado(List<String> servicios, boolean llegada) {
        for (String s : servicios) if (s != null && s.startsWith(prefijo(llegada))) return s;
        return null;
    }

    static double precioDe(String linea) {
        try {
            return Double.parseDouble(linea.substring(linea.indexOf("S/ ") + 3, linea.lastIndexOf(')')));
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
