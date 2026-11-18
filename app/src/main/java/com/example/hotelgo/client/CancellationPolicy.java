package com.example.hotelgo.client;

import com.example.hotelgo.model.Reservation;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Política de cancelación simulada (no se mueve dinero real): reembolso total hasta 2 días antes del check-in,
 * la mitad el día anterior y nada el mismo día o después. Una reserva aún pendiente se reembolsa completa porque
 * el hotel todavía no la confirmó.
 */
public final class CancellationPolicy {

    private CancellationPolicy() {
    }

    /** Porcentaje (0, 50 o 100) que se devuelve si se cancela hoy. */
    public static int refundPercent(Reservation reservation, LocalDate today) {
        if (Reservation.PENDING.equals(reservation.getStatus())) return 100;
        long daysBefore = ChronoUnit.DAYS.between(today, reservation.getCheckInDate());
        if (daysBefore >= 2) return 100;
        if (daysBefore == 1) return 50;
        return 0;
    }

    public static double refundAmount(Reservation reservation, LocalDate today) {
        return reservation.getTotal() * refundPercent(reservation, today) / 100.0;
    }

    /** Texto de la política para el diálogo de cancelación. */
    public static String describe(Reservation reservation, LocalDate today) {
        int percent = refundPercent(reservation, today);
        String rule = "Política: reembolso total hasta 2 días antes del check-in, 50% el día anterior y sin "
                + "reembolso el mismo día.";
        if (percent == 0) {
            return rule + "\n\nCancelando hoy no recibirás reembolso.";
        }
        return rule + "\n\nCancelando hoy recibirás " + percent + "% (" + money(refundAmount(reservation, today))
                + ") de reembolso simulado a tu tarjeta.";
    }

    public static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }
}
