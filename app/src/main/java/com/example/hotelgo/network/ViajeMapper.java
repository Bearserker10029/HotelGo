package com.example.hotelgo.network;

import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.network.dto.TaxistaDto;
import com.example.hotelgo.network.dto.ViajeDto;

/** Traduce la respuesta de la API (ViajeDto) al modelo que usan las pantallas del huésped (TaxiService). */
public final class ViajeMapper {

    /** Velocidad media urbana para estimar la llegada a partir de la ubicación real del taxista. */
    private static final double VELOCIDAD_KMH = 25.0;

    private ViajeMapper() {
    }

    /** La API usa EN_CAMINO / EN_TRASLADO; la app los muestra con espacio ("EN CAMINO"). */
    public static String estadoDeApp(String estadoApi) {
        if (estadoApi == null) return TaxiService.SOLICITADO;
        switch (estadoApi) {
            case "ASIGNADO":
                return TaxiService.ASIGNADO;
            case "EN_CAMINO":
                return TaxiService.EN_CAMINO;
            case "EN_TRASLADO":
                return TaxiService.EN_TRASLADO;
            case "FINALIZADO":
                return TaxiService.FINALIZADO;
            case "CANCELADO":
                return TaxiService.CANCELADO;
            default:
                return TaxiService.SOLICITADO;
        }
    }

    /** Copia al servicio el estado, el código QR, el taxista y su ubicación que informa el servidor. */
    public static void aplicar(TaxiService servicio, ViajeDto dto) {
        if (dto.id != null) servicio.setServerId(dto.id);
        if (dto.codigoQr != null) servicio.setQrCode(dto.codigoQr);
        servicio.setStatus(estadoDeApp(dto.estado));

        TaxistaDto c = dto.conductor;
        if (c == null) {
            servicio.clearDriver();
            servicio.setEtaMinutes(0);
            return;
        }
        String nombre = ((c.nombres != null ? c.nombres : "") + " " + (c.apellidos != null ? c.apellidos : "")).trim();
        servicio.assignDriver(nombre.isEmpty() ? "Taxista HotelGo" : nombre, 0,
                c.valoracionPromedio != null ? c.valoracionPromedio.floatValue() : 0f,
                "Taxi HotelGo", // la API aun no guarda marca/modelo/color del auto
                c.placaAuto != null ? c.placaAuto : "—",
                c.telefono != null ? c.telefono : "");
        servicio.setDriverId(c.id);
        servicio.setDriverPhotoUrl(c.fotoUrl);

        if (dto.ubicacion != null && dto.ubicacion.latitud != null && dto.ubicacion.longitud != null) {
            servicio.setTaxiLocation(dto.ubicacion.latitud, dto.ubicacion.longitud);
            servicio.setEtaMinutes(estimarEta(servicio));
        } else {
            servicio.setTaxiLocation(null, null);
            servicio.setEtaMinutes(0);
        }
    }

    /** Minutos hasta el hotel (taxista por llegar) o hasta el aeropuerto (en traslado); 0 si no se puede estimar. */
    static int estimarEta(TaxiService s) {
        if (!s.hasTaxiLocation()) return 0;
        double destinoLat;
        double destinoLng;
        if (TaxiService.EN_TRASLADO.equals(s.getStatus())) {
            if (!s.getAirport().hasLocation()) return 0;
            destinoLat = s.getAirport().getLatitude();
            destinoLng = s.getAirport().getLongitude();
        } else if (TaxiService.ASIGNADO.equals(s.getStatus()) || TaxiService.EN_CAMINO.equals(s.getStatus())) {
            destinoLat = s.getHotel().getLatitude();
            destinoLng = s.getHotel().getLongitude();
        } else {
            return 0;
        }
        double km = distanciaKm(s.getTaxiLatitude(), s.getTaxiLongitude(), destinoLat, destinoLng);
        return (int) Math.max(1, Math.round(km / VELOCIDAD_KMH * 60));
    }

    /** Distancia entre dos puntos (formula de haversine). */
    static double distanciaKm(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
