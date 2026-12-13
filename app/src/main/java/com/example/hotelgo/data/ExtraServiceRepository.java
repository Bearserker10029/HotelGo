package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.ExtraService;
import com.example.hotelgo.model.HotelService;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExtraServiceRepository {
    private ExtraServiceRepository() {}
    /** Servicios del hotel del admin que tiene la sesión. */
    public static List<ExtraService> getServices() {
        return convert(AdminHotelRepository.getServices());
    }

    /** Servicios de un hotel concreto (la reserva de un cliente). */
    public static List<ExtraService> getServices(int hotelId) {
        return convert(HotelServiceRepository.getForHotel(hotelId));
    }

    private static List<ExtraService> convert(List<HotelService> services) {
        List<ExtraService> result = new ArrayList<>();
        for (HotelService service : services) {
            if (!service.isAvailable()) continue;
            // Los traslados se piden desde sus propias tarjetas: no son servicios adicionales sueltos
            if (service.isTransfer()) continue;
            String price = service.isPaid() ? String.format(Locale.US, "S/ %.2f", service.getPrice()) : "Gratis";
            result.add(new ExtraService(service.getId(), service.getName(), price, service.getIconRes()));
        }
        return result;
    }
}
