package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.ExtraService;

import java.util.ArrayList;
import java.util.List;

public class ExtraServiceRepository {
    public static List<ExtraService> getServices() {
        List<ExtraService> services = new ArrayList<>();
        services.add(new ExtraService(ExtraService.ID_TAXI, "Solicitar Taxi", "Precio variable", R.drawable.ic_taxi));
        services.add(new ExtraService(2, "Servicio al cuarto", "Desde S/ 20", R.drawable.ic_restaurant));
        services.add(new ExtraService(3, "Lavandería", "S/ 10 por prenda", R.drawable.ic_document));
        return services;
    }
}
