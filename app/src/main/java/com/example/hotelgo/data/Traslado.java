package com.example.hotelgo.data;

import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;
import java.util.List;
import java.util.Locale;

/**
 * Cuánto paga el huésped por un traslado y cómo queda anotado en su reserva.
 *
 * <p>El traslado es un servicio creado por el hotel (con su propio precio). Si el total de la reserva
 * llega al monto mínimo configurado en las políticas, es gratis; si no, se cobra el precio del servicio.
 * Si no hay monto mínimo, siempre se cobra.</p>
 */
public final class Traslado {
    public static final double NO_DISPONIBLE = -1;

    private Traslado() {}

    /**
     * Regla única del traslado.
     *
     * @return 0 si es gratis, el precio si es pagado, o {@link #NO_DISPONIBLE} si el hotel no lo ofrece.
     */
    public static double costo(HotelService servicio, double totalReserva, double montoMinimo) {
        if (servicio == null || !servicio.isAvailable()) return NO_DISPONIBLE;
        if (montoMinimo > 0 && totalReserva >= montoMinimo) return 0;
        // Un traslado marcado sin costo es gratis para todos
        if (!servicio.isPaid()) return 0;
        return servicio.getPrice() > 0 ? servicio.getPrice() : NO_DISPONIBLE;
    }

    /** Misma regla, resolviendo el servicio y el monto mínimo del hotel. */
    public static double costo(int hotelId, double totalReserva, boolean llegada) {
        Hotel hotel = HotelRepository.findById(hotelId);
        return costo(HotelServiceRepository.transferForHotel(hotelId, llegada), totalReserva,
                hotel != null ? hotel.getTaxiMinAmount() : 0);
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
