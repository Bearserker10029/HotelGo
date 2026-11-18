package com.example.hotelgo.admin;

import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.Review;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Estadísticas mensuales del hotel a partir de sus reservas reales y de las reseñas: ocupación, ingresos y valoración
 * promedio. Solo cuentan las reservas confirmadas o completadas (las pendientes y canceladas no ocupan ni facturan).
 */
public final class AdminStats {

    private AdminStats() {
    }

    public static final class Month {
        public final YearMonth month;
        /** Noches ocupadas sobre las noches disponibles del mes (habitaciones × días), de 0 a 100. */
        public final double occupancyPct;
        /** Total de las reservas cuyo check-in cae en el mes. */
        public final double income;
        public final int bookings;
        /** Promedio de estrellas de las reseñas del mes; 0 si no hubo ninguna. */
        public final double avgRating;
        public final int ratingCount;

        Month(YearMonth month, double occupancyPct, double income, int bookings, double avgRating, int ratingCount) {
            this.month = month;
            this.occupancyPct = occupancyPct;
            this.income = income;
            this.bookings = bookings;
            this.avgRating = avgRating;
            this.ratingCount = ratingCount;
        }
    }

    /** Los últimos {@code months} meses, del más antiguo al {@code last} (el actual). */
    public static List<Month> compute(List<Booking> bookings, int roomCount, List<Review> reviews,
                                      YearMonth last, int months) {
        List<Month> result = new ArrayList<>();
        for (int i = months - 1; i >= 0; i--) {
            YearMonth month = last.minusMonths(i);
            LocalDate start = month.atDay(1);
            LocalDate end = month.plusMonths(1).atDay(1); // exclusivo

            long occupiedNights = 0;
            double income = 0;
            int count = 0;
            for (Booking b : bookings) {
                if (!counts(b)) continue;
                LocalDate in = parse(b.getFechaCheckinIso());
                LocalDate out = parse(b.getFechaCheckoutIso());
                if (in == null || out == null) continue;
                LocalDate from = in.isAfter(start) ? in : start;
                LocalDate to = out.isBefore(end) ? out : end;
                if (to.isAfter(from)) occupiedNights += to.toEpochDay() - from.toEpochDay();
                if (YearMonth.from(in).equals(month)) {
                    income += b.getTotal();
                    count++;
                }
            }
            double available = (double) Math.max(roomCount, 0) * month.lengthOfMonth();
            double occupancy = available <= 0 ? 0 : Math.min(100, occupiedNights * 100.0 / available);

            double ratingSum = 0;
            int ratings = 0;
            for (Review r : reviews) {
                LocalDate date = parse(r.getIsoDate());
                if (date != null && YearMonth.from(date).equals(month) && r.getRating() > 0) {
                    ratingSum += r.getRating();
                    ratings++;
                }
            }
            result.add(new Month(month, occupancy, income, count, ratings == 0 ? 0 : ratingSum / ratings, ratings));
        }
        return result;
    }

    private static boolean counts(Booking b) {
        return "confirmed".equals(b.getEstado()) || "completed".equals(b.getEstado());
    }

    private static LocalDate parse(String iso) {
        if (iso == null) return null;
        try {
            return LocalDate.parse(iso);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
