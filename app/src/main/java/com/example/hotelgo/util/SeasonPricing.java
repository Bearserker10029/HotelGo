package com.example.hotelgo.util;

import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Room;
import com.example.hotelgo.model.Season;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Precio de una estadía con las temporadas del hotel. Cada noche paga la tarifa base de la habitación más el recargo
 * de la temporada en la que cae; si coinciden dos temporadas se aplica la de mayor recargo.
 */
public final class SeasonPricing {

    private SeasonPricing() {
    }

    /** Temporada que aplica a esa noche, o null si es tarifa normal. */
    public static Season seasonFor(Hotel hotel, LocalDate night) {
        Season best = null;
        if (hotel == null) return null;
        for (Season season : hotel.getSeasons()) {
            if (season.getRecargoPct() > 0 && season.covers(night)
                    && (best == null || season.getRecargoPct() > best.getRecargoPct())) {
                best = season;
            }
        }
        return best;
    }

    public static double nightPrice(Hotel hotel, Room room, LocalDate night) {
        Season season = seasonFor(hotel, night);
        double base = room.getPricePerNight();
        return season == null ? base : base * (1 + season.getRecargoPct() / 100.0);
    }

    /** Alojamiento (sin servicios ni IGV): suma de cada noche desde el check-in hasta el día anterior al check-out. */
    public static double stayCost(Hotel hotel, Room room, LocalDate checkIn, LocalDate checkOut) {
        double total = 0;
        for (LocalDate night = checkIn; night.isBefore(checkOut); night = night.plusDays(1)) {
            total += nightPrice(hotel, room, night);
        }
        return total;
    }

    /** Lo que se paga de más por temporada: estadía con temporadas menos la tarifa base. */
    public static double surcharge(Hotel hotel, Room room, LocalDate checkIn, LocalDate checkOut) {
        long nights = Math.max(0, checkOut.toEpochDay() - checkIn.toEpochDay());
        return stayCost(hotel, room, checkIn, checkOut) - room.getPricePerNight() * nights;
    }

    /** "Fiestas Patrias +30%" para las temporadas que tocan la estadía; vacío si no toca ninguna. */
    public static String label(Hotel hotel, LocalDate checkIn, LocalDate checkOut) {
        Map<String, Season> found = new LinkedHashMap<>();
        for (LocalDate night = checkIn; night.isBefore(checkOut); night = night.plusDays(1)) {
            Season season = seasonFor(hotel, night);
            if (season != null) found.put(season.getNombre(), season);
        }
        StringBuilder text = new StringBuilder();
        for (Season season : found.values()) {
            if (text.length() > 0) text.append(", ");
            text.append(String.format(Locale.US, "%s +%d%%", season.getNombre(), season.getRecargoPct()));
        }
        return text.toString();
    }
}
