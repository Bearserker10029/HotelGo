package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.ExtraService;
import com.example.hotelgo.model.HotelService;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExtraServiceRepository {
    private ExtraServiceRepository() {}
    public static List<ExtraService> getServices() {
        List<ExtraService> result = new ArrayList<>();
        for (HotelService service : AdminHotelRepository.getServices()) {
            String price = service.isPaid() ? String.format(Locale.US, "S/ %.2f", service.getPrice()) : "Gratis";
            result.add(new ExtraService(service.getId(), service.getName(), price, service.getIconRes()));
        }
        return result;
    }
}
