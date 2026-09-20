package com.example.hotelgo.data;

import com.example.hotelgo.model.Reservation;

import java.util.ArrayList;
import java.util.List;

public class ReservationRepository {
    public static List<Reservation> get(boolean past) {
        List<Reservation> reservations = new ArrayList<>();
        if (!past) {
            reservations.add(new Reservation(1, 1, 2, "2 Adultos", Reservation.CONFIRMED, "20 Oct 2023", "23 Oct 2023", "HG-12345"));
        } else {
            reservations.add(new Reservation(2, 2, 1, "1 Adulto", Reservation.COMPLETED, "10 Sep 2023", "12 Sep 2023", "HG-98765"));
        }
        return reservations;
    }

    public static int count() {
        return 2;
    }

    public static Reservation findById(int id) {
        return new Reservation(id, 1, 2, "2 Adultos", Reservation.CONFIRMED, "20 Oct 2023", "23 Oct 2023", "HG-12345");
    }
}
