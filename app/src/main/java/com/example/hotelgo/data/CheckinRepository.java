package com.example.hotelgo.data;

import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.CheckinGuest;
import com.example.hotelgo.model.PendingCheckout;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Control diario del admin. Las llegadas salen de las reservas confirmadas del hotel cuya estadía incluye hoy (el
 * check-in se registra al escanear el QR del huésped o a mano); las salidas se arman a partir de los checkouts
 * pendientes de cobro (el id de la salida es el id del PendingCheckout).
 */
public class CheckinRepository {

    public static List<CheckinGuest> getArrivals() {
        LocalDate today = LocalDate.now();
        List<CheckinGuest> arrivals = new ArrayList<>();
        for (Booking b : BookingRepository.getAll()) {
            if (!BookingRepository.CONFIRMED.equals(b.getEstado())) continue;
            if (!staysToday(b, today)) continue;
            CheckinGuest guest = new CheckinGuest(b.getId(), b.getHuesped(),
                    b.getHabitacion() + " • " + b.getCodigo(), CheckinGuest.TIPO_CHECKIN);
            if (b.getCheckinEn() > 0) guest.marcarRegistrado();
            arrivals.add(guest);
        }
        return arrivals;
    }

    /** ¿Hoy cae dentro de la estadía (check-in incluido, check-out excluido)? */
    public static boolean staysToday(Booking b, LocalDate today) {
        try {
            LocalDate in = LocalDate.parse(b.getFechaCheckinIso());
            LocalDate out = LocalDate.parse(b.getFechaCheckoutIso());
            return !today.isBefore(in) && today.isBefore(out);
        } catch (DateTimeParseException | NullPointerException e) {
            return false;
        }
    }

    public static void registerArrival(int id) {
        Booking booking = BookingRepository.findById(id);
        if (booking != null) BookingRepository.registerCheckin(booking);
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
