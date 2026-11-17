package com.example.hotelgo.data;

import com.example.hotelgo.model.Reservation;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Estadísticas del cliente calculadas con sus reservas reales (no datos de ejemplo):
 * gasto por mes, noches por hotel y totales. Son funciones puras sobre la lista que se les pasa.
 */
public final class ClientStatsRepository {

    /** Mismo IGV que se cobra al confirmar la reserva (ConfirmReservationFragment). */
    public static final double IGV_RATE = 0.18;

    private static final String[] MONTHS =
            {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};

    private ClientStatsRepository() {
    }

    /** Series para un gráfico: una etiqueta y un valor por punto. */
    public static final class Series {
        public final List<String> labels = new ArrayList<>();
        public final List<Float> values = new ArrayList<>();
    }

    public static final class Summary {
        public final int completedStays;
        public final int nights;
        public final double totalSpent;

        Summary(int completedStays, int nights, double totalSpent) {
            this.completedStays = completedStays;
            this.nights = nights;
            this.totalSpent = totalSpent;
        }
    }

    /** Total pagado por una reserva: noches × precio de la habitación + IGV. */
    public static double totalOf(Reservation reservation) {
        if (reservation.getTotal() > 0) return reservation.getTotal();
        com.example.hotelgo.model.Room room = RoomRepository.findById(reservation.getHotelId(), reservation.getRoomId());
        if (room == null) return 0;
        double pricePerNight = room.getPricePerNight();
        return pricePerNight * reservation.getNights() * (1 + IGV_RATE);
    }

    /**
     * Gasto de las estadías completadas por mes de salida, para los {@code months} meses que
     * terminan en {@code lastMonth} (incluido). Los meses sin gasto quedan en 0.
     */
    public static Series spendingByMonth(List<Reservation> reservations, YearMonth lastMonth, int months) {
        Map<YearMonth, Double> buckets = new LinkedHashMap<>();
        for (int i = months - 1; i >= 0; i--) {
            buckets.put(lastMonth.minusMonths(i), 0.0);
        }
        for (Reservation r : reservations) {
            if (!Reservation.COMPLETED.equals(r.getStatus())) continue;
            YearMonth month = YearMonth.from(r.getCheckOutDate());
            if (buckets.containsKey(month)) {
                buckets.put(month, buckets.get(month) + totalOf(r));
            }
        }

        Series series = new Series();
        for (Map.Entry<YearMonth, Double> entry : buckets.entrySet()) {
            series.labels.add(MONTHS[entry.getKey().getMonthValue() - 1]);
            series.values.add(entry.getValue().floatValue());
        }
        return series;
    }

    /** Noches reservadas por hotel (sin contar las canceladas), del hotel con más noches al que menos tiene. */
    public static Series nightsByHotel(List<Reservation> reservations) {
        Map<Integer, Integer> nightsByHotel = new LinkedHashMap<>();
        for (Reservation r : reservations) {
            if (Reservation.CANCELLED.equals(r.getStatus())) continue;
            nightsByHotel.merge(r.getHotelId(), r.getNights(), Integer::sum);
        }

        List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(nightsByHotel.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        Series series = new Series();
        for (Map.Entry<Integer, Integer> entry : sorted) {
            com.example.hotelgo.model.Hotel hotel = HotelRepository.findById(entry.getKey());
            series.labels.add(hotel != null ? hotel.getName() : "Hotel no disponible");
            series.values.add(entry.getValue().floatValue());
        }
        return series;
    }

    /** Totales de las estadías completadas. */
    public static Summary summary(List<Reservation> reservations) {
        int stays = 0;
        int nights = 0;
        double spent = 0;
        for (Reservation r : reservations) {
            if (!Reservation.COMPLETED.equals(r.getStatus())) continue;
            stays++;
            nights += r.getNights();
            spent += totalOf(r);
        }
        return new Summary(stays, nights, spent);
    }
}
