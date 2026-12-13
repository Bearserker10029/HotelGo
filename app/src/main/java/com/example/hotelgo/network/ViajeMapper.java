package com.example.hotelgo.network;

import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.network.dto.TaxistaDto;
import com.example.hotelgo.network.dto.ViajeDto;

import java.util.Locale;

/** Traduce la respuesta de la API (ViajeDto) al modelo que usan las pantallas del huésped y del taxista (TaxiService). */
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

    /** Construye un TaxiService completo a partir de un ViajeDto devuelto por GET /api/viajes. */
    public static TaxiService desdeDto(ViajeDto dto) {
        String codigo = dto.codigoReserva != null && !dto.codigoReserva.isEmpty()
                ? dto.codigoReserva
                : (dto.id != null ? "TX-" + dto.id : "TX-0000");
        String hotelNombre = dto.hotelNombre != null && !dto.hotelNombre.isEmpty() ? dto.hotelNombre : "Hotel";
        String hotelDireccion = dto.hotelDireccion != null ? dto.hotelDireccion : "";
        double origLat = dto.origenLatitud != null ? dto.origenLatitud : -13.5147;
        double origLng = dto.origenLongitud != null ? dto.origenLongitud : -71.9754;
        Hotel hotel = new Hotel(0, hotelNombre, "", 0f, 0, hotelDireccion, "", origLat, origLng);

        String aeroNombre = dto.aeropuerto != null && !dto.aeropuerto.isEmpty() ? dto.aeropuerto : "Aeropuerto";
        String distanciaTexto = "Traslado al aeropuerto";
        if (dto.origenLatitud != null && dto.origenLongitud != null
                && dto.destinoLatitud != null && dto.destinoLongitud != null) {
            double km = distanciaKm(dto.origenLatitud, dto.origenLongitud, dto.destinoLatitud, dto.destinoLongitud);
            int min = (int) Math.max(5, Math.round(km / VELOCIDAD_KMH * 60));
            distanciaTexto = String.format(Locale.US, "%.0f km • %d min", Math.max(1.0, km), min);
        }
        // Antes era siempre "CUZ": el mapa dibujaba el destino en Cusco aunque el viaje fuera a otro aeropuerto
        Airport airport = new Airport(0, aeroNombre, TaxiRepository.airportCodeForName(aeroNombre), distanciaTexto);

        TaxiService servicio = new TaxiService(codigo, hotel, airport);
        servicio.setGuestName(dto.pasajero != null && !dto.pasajero.isEmpty() ? dto.pasajero : "Huésped");
        aplicar(servicio, dto);
        return servicio;
    }

    /** Copia al servicio el estado, el código QR, el taxista y su ubicación que informa el servidor. */
    public static void aplicar(TaxiService servicio, ViajeDto dto) {
        if (dto.id != null) servicio.setServerId(dto.id);
        if (dto.codigoQr != null) servicio.setQrCode(dto.codigoQr);
        servicio.setStatus(estadoDeApp(dto.estado));
        servicio.setScheduledAt(dto.fechaHoraProgramada);
        servicio.setGuestPhotoUrl(dto.pasajeroFotoUrl);
        if (dto.cantidadPasajeros != null) servicio.setPassengerCount(dto.cantidadPasajeros);
        if (dto.cantidadNinos != null) servicio.setChildrenCount(dto.cantidadNinos);
        if (dto.cantidadMascotas != null) servicio.setPetsCount(dto.cantidadMascotas);
        if (dto.monto != null) servicio.setAmount(dto.monto);
        if (dto.sentido != null) servicio.setPickup("AEROPUERTO_HOTEL".equals(dto.sentido));
        if (dto.requiereAccesible != null) servicio.setAccessibleRequired(dto.requiereAccesible);

        TaxistaDto c = dto.conductor;
        if (c == null) {
            servicio.clearDriver();
            servicio.setEtaMinutes(0);
            return;
        }
        String nombre = ((c.nombres != null ? c.nombres : "") + " " + (c.apellidos != null ? c.apellidos : "")).trim();
        servicio.assignDriver(nombre.isEmpty() ? "Taxista HotelGo" : nombre, 0,
                c.valoracionPromedio != null ? c.valoracionPromedio.floatValue() : 0f,
                vehiculo(c),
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

    /** Arma la descripción del auto con marcaAuto, modeloAuto y colorAuto, o "Taxi HotelGo" si están vacíos. */
    static String vehiculo(TaxistaDto c) {
        if (c == null) return "Taxi HotelGo";
        StringBuilder sb = new StringBuilder();
        for (String parte : new String[]{c.marcaAuto, c.modeloAuto, c.colorAuto}) {
            if (parte != null && !parte.trim().isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(parte.trim());
            }
        }
        return sb.length() > 0 ? sb.toString() : "Taxi HotelGo";
    }

    /** Minutos hasta el hotel (taxista por llegar) o hasta el aeropuerto (en traslado); 0 si no se puede estimar. */
    static int estimarEta(TaxiService s) {
        if (!s.hasTaxiLocation()) return 0;
        double destinoLat;
        double destinoLng;
        boolean traslado = TaxiService.EN_TRASLADO.equals(s.getStatus());
        if (!traslado && !TaxiService.ASIGNADO.equals(s.getStatus()) && !TaxiService.EN_CAMINO.equals(s.getStatus())) {
            return 0;
        }
        if (traslado != s.isPickup()) {
            if (!s.getAirport().hasLocation()) return 0;
            destinoLat = s.getAirport().getLatitude();
            destinoLng = s.getAirport().getLongitude();
        } else {
            destinoLat = s.getHotel().getLatitude();
            destinoLng = s.getHotel().getLongitude();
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
