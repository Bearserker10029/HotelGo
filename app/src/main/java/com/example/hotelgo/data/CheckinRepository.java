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

    static {
        arrivals.add(new CheckinGuest(1, "Jorge Mendoza", "Hab. 204 • ETA: 14:00", CheckinGuest.TIPO_CHECKIN));
        arrivals.add(new CheckinGuest(2, "Patricia Ramos", "Hab. 301 • ETA: 15:30", CheckinGuest.TIPO_CHECKIN));
        arrivals.add(new CheckinGuest(3, "Diego Flores", "Hab. 105 • ETA: 16:00", CheckinGuest.TIPO_CHECKIN));
        arrivals.add(new CheckinGuest(4, "Sofía Ramírez", "Hab. 302 • ETA: 17:15", CheckinGuest.TIPO_CHECKIN));
        arrivals.add(new CheckinGuest(5, "Valeria Quispe", "Hab. 205 • ETA: 18:30", CheckinGuest.TIPO_CHECKIN));
    }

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
