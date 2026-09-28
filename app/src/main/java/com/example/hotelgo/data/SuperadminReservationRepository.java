package com.example.hotelgo.data;

import com.example.hotelgo.model.SuperadminReservation;
import com.example.hotelgo.superadmin.ChipFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SuperadminReservationRepository {

    private static final List<SuperadminReservation> reservations = Arrays.asList(
            // Kuntur Wasi Boutique (1)
            new SuperadminReservation(1, "María García", "Confirmada", SuperadminReservation.STATUS_CONFIRMED,
                    "#RES-4850", "15 Sep - 18 Sep 2026", "Suite Deluxe"),
            new SuperadminReservation(1, "John Smith", "Pendiente", SuperadminReservation.STATUS_PENDING,
                    "#RES-4848", "16 Sep - 20 Sep 2026", "Doble Superior"),
            new SuperadminReservation(1, "Ana Torres", "Cancelada", SuperadminReservation.STATUS_CANCELLED,
                    "#RES-4845", "14 Sep - 15 Sep 2026", "Individual"),
            // Casa Andina Select (2)
            new SuperadminReservation(2, "Luis Paredes", "Confirmada", SuperadminReservation.STATUS_CONFIRMED,
                    "#RES-5102", "20 Sep - 23 Sep 2026", "Doble Estándar"),
            new SuperadminReservation(2, "Camila Rojas", "Confirmada", SuperadminReservation.STATUS_CONFIRMED,
                    "#RES-5097", "18 Sep - 19 Sep 2026", "Suite Junior"),
            // Tierra Viva Piura (4)
            new SuperadminReservation(4, "Pedro Vargas", "Cancelada", SuperadminReservation.STATUS_CANCELLED,
                    "#RES-3310", "02 Sep - 05 Sep 2026", "Matrimonial"),
            // Máncora Beach House (5)
            new SuperadminReservation(5, "Sofía Díaz", "Pendiente", SuperadminReservation.STATUS_PENDING,
                    "#RES-6021", "25 Sep - 28 Sep 2026", "Bungalow Vista al Mar"),
            new SuperadminReservation(5, "Diego Ramos", "Confirmada", SuperadminReservation.STATUS_CONFIRMED,
                    "#RES-6015", "21 Sep - 24 Sep 2026", "Bungalow Familiar")
    );

    public static List<SuperadminReservation> getReservations() {
        return reservations;
    }

    /**
     * Reservas de un hotel filtradas por estado (STATUS_CONFIRMED, STATUS_PENDING, STATUS_CANCELLED;
     * null = todas) y por huésped o código.
     */
    public static List<SuperadminReservation> filter(int hotelId, String query, String statusCode) {
        String q = ChipFilter.normalize(query);
        List<SuperadminReservation> result = new ArrayList<>();
        for (SuperadminReservation r : getByHotel(hotelId)) {
            if ((statusCode == null || statusCode.equals(r.getStatusCode()))
                    && ChipFilter.matches(q, r.getGuestName(), r.getReservationCode())) {
                result.add(r);
            }
        }
        return result;
    }

    /** Reservas de un hotel en particular (detalle del hotel). */
    public static List<SuperadminReservation> getByHotel(int hotelId) {
        List<SuperadminReservation> result = new ArrayList<>();
        for (SuperadminReservation r : reservations) {
            if (r.getHotelId() == hotelId) result.add(r);
        }
        return result;
    }
}
