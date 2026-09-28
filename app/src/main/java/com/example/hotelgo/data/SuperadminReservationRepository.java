package com.example.hotelgo.data;

import com.example.hotelgo.model.SuperadminReservation;
import java.util.Arrays;
import java.util.List;

public class SuperadminReservationRepository {

    private static final List<SuperadminReservation> reservations = Arrays.asList(
            new SuperadminReservation("María García", "Confirmada", SuperadminReservation.STATUS_CONFIRMED,
                    "#RES-4850", "15 Sep - 18 Sep 2026", "Suite Deluxe"),
            new SuperadminReservation("John Smith", "Pendiente", SuperadminReservation.STATUS_PENDING,
                    "#RES-4848", "16 Sep - 20 Sep 2026", "Doble Superior"),
            new SuperadminReservation("Ana Torres", "Cancelada", SuperadminReservation.STATUS_CANCELLED,
                    "#RES-4845", "14 Sep - 15 Sep 2026", "Individual")
    );

    public static List<SuperadminReservation> getReservations() {
        return reservations;
    }
}