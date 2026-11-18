package com.example.hotelgo.data;

import androidx.annotation.Nullable;

import com.example.hotelgo.model.ExtraService;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Servicios adicionales que el cliente puede sumar al reservar en un hotel. Salen del propio hotel (los publica su
 * admin en Firestore); mientras un hotel no publique los suyos se muestran los estándar, como antes.
 */
public final class ExtraServiceRepository {
    private ExtraServiceRepository() {}

    /** Servicios estándar: se muestran mientras el hotel no publique su propia lista. */
    public static List<HotelService> defaults() {
        List<HotelService> list = new ArrayList<>();
        list.add(service(1, "Wifi", "Internet de alta velocidad en todo el hotel", 0, false));
        list.add(service(2, "Desayuno buffet", "Productos locales de 6:30 a 10:00", 35, true));
        list.add(service(3, "Servicio al cuarto", "Carta disponible las 24 horas", 45, true));
        list.add(service(4, "Spa andino", "Masajes con piedras calientes y muña", 120, true));
        list.add(service(5, "Lavandería", "Lavado y planchado en el día", 25, true));
        list.add(service(6, "Tour Valle Sagrado", "Salida 7:00, incluye almuerzo", 180, true));
        list.add(service(7, "Transfer al aeropuerto", "Taxi privado con conductor verificado", 45, true));
        list.add(service(8, "Piscina climatizada", "Acceso libre de 8:00 a 20:00", 0, false));
        return list;
    }

    private static HotelService service(int id, String name, String description, double price, boolean paid) {
        return new HotelService(id, name, description, price, paid, AdminHotelRepository.iconFor(name), 0);
    }

    /**
     * Los servicios de este hotel: los que publicó su admin (aunque sean ninguno) o, si todavía no publicó su lista,
     * los estándar.
     */
    public static List<HotelService> forHotel(@Nullable Hotel hotel) {
        List<HotelService> own = hotel != null ? hotel.getServices() : null;
        return own != null ? new ArrayList<>(own) : defaults();
    }

    /** Lo mismo, listo para la fila de servicios del detalle de la reserva. */
    public static List<ExtraService> getServices(@Nullable Hotel hotel) {
        return rowOf(forHotel(hotel));
    }

    /** Fila de servicios del detalle a partir de cualquier lista (p. ej. la del propio admin). */
    public static List<ExtraService> rowOf(List<HotelService> services) {
        List<ExtraService> result = new ArrayList<>();
        for (HotelService service : services) {
            String price = service.isPaid() ? String.format(Locale.US, "S/ %.2f", service.getPrice()) : "Gratis";
            result.add(new ExtraService(service.getId(), service.getName(), price,
                    AdminHotelRepository.iconFor(service.getName())));
        }
        return result;
    }
}
