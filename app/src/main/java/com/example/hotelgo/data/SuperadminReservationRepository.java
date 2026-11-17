package com.example.hotelgo.data;

import com.example.hotelgo.model.SuperadminReservation;
import com.example.hotelgo.superadmin.ChipFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SuperadminReservationRepository {

    private static final List<SuperadminReservation> reservations = new ArrayList<>();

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
