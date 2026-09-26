package com.example.hotelgo.data;

import com.example.hotelgo.model.ActivityItem;

import java.util.ArrayList;
import java.util.List;

/** Actividad reciente del hotel para el dashboard del admin. */
public class DashboardRepository {

    public static List<ActivityItem> getRecentActivity() {
        List<ActivityItem> items = new ArrayList<>();
        items.add(new ActivityItem(ActivityItem.TIPO_RESERVA, "Nueva reserva",
                "María Gutiérrez, Suite Imperial", "Hace 5 min"));
        items.add(new ActivityItem(ActivityItem.TIPO_CHECKIN, "Check-in",
                "Jorge Mendoza, Hab. 204", "Hace 1h"));
        items.add(new ActivityItem(ActivityItem.TIPO_CANCEL, "Cancelación",
                "Patricia Ramos, Hab. 108", "Hace 3h"));
        items.add(new ActivityItem(ActivityItem.TIPO_RESERVA, "Nueva reserva",
                "Carlos Flores, Doble Superior", "Hace 4h"));
        items.add(new ActivityItem(ActivityItem.TIPO_CHECKIN, "Check-out",
                "Roberto Díaz, Hab. 103", "Hace 6h"));
        return items;
    }
}
