package com.example.hotelgo.data;

import com.example.hotelgo.model.CheckinGuest;
import com.example.hotelgo.model.PendingCheckout;

import java.util.ArrayList;
import java.util.List;

/**
 * Control diario del admin. Las llegadas son propias; las salidas se arman a partir de
 * los checkouts pendientes de cobro (el id de la salida es el id del PendingCheckout).
 */
public class CheckinRepository {

    private static final List<CheckinGuest> arrivals = new ArrayList<>();


    public static synchronized List<CheckinGuest> getArrivals() {
        return new ArrayList<>(arrivals);
    }

    public static synchronized void registerArrival(int id) {
        for (CheckinGuest g : arrivals) {
            if (g.getId() == id) g.marcarRegistrado();
        }
    }

    public static List<CheckinGuest> getDepartures() {
        List<CheckinGuest> departures = new ArrayList<>();
        for (PendingCheckout c : CheckoutChargeRepository.getAll()) {
            String detail = c.getRoomLabel().split(" • ")[0]
                    + (c.isFromApp() ? " • Checkout hecho en la app" : " • Límite: 11:00");
            CheckinGuest guest = new CheckinGuest(c.getId(), c.getGuestName(), detail, CheckinGuest.TIPO_CHECKOUT);
            if (c.isCharged()) guest.marcarRegistrado();
            departures.add(guest);
        }
        return departures;
    }
}
