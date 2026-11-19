package com.example.hotelgo.model;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeParseException;

/**
 * Temporada con tarifa especial de un hotel (p. ej. Fiestas Patrias o Inti Raymi). Se repite cada año: las fechas son
 * solo día y mes ("MM-dd") y el recargo es un porcentaje sobre la tarifa base. Es también el documento anidado que
 * Firestore guarda en hoteles/{id}.temporadas, por eso tiene constructor vacío y getters/setters públicos.
 */
public class Season {
    private String nombre;
    private String desde; // "MM-dd"
    private String hasta; // "MM-dd", inclusive; puede ser "anterior" a desde si la temporada cruza fin de año
    private int recargoPct;

    public Season() {
    }

    public Season(String nombre, String desde, String hasta, int recargoPct) {
        this.nombre = nombre;
        this.desde = desde;
        this.hasta = hasta;
        this.recargoPct = recargoPct;
    }

    public String getNombre() { return nombre == null ? "" : nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDesde() { return desde; }
    public void setDesde(String desde) { this.desde = desde; }
    public String getHasta() { return hasta; }
    public void setHasta(String hasta) { this.hasta = hasta; }
    public int getRecargoPct() { return recargoPct; }
    public void setRecargoPct(int recargoPct) { this.recargoPct = recargoPct; }

    /** ¿Esa noche cae dentro de la temporada? Una fecha mal escrita nunca coincide (no rompe la reserva). */
    public boolean covers(LocalDate night) {
        try {
            MonthDay from = MonthDay.parse("--" + desde);
            MonthDay to = MonthDay.parse("--" + hasta);
            MonthDay day = MonthDay.from(night);
            if (!from.isAfter(to)) return !day.isBefore(from) && !day.isAfter(to);
            return !day.isBefore(from) || !day.isAfter(to); // cruza el fin de año (24 dic – 2 ene)
        } catch (DateTimeParseException | NullPointerException e) {
            return false;
        }
    }

    /** "28/07 – 30/07" para mostrarlo. */
    public String rangeLabel() {
        return format(desde) + " – " + format(hasta);
    }

    private static String format(String monthDay) {
        if (monthDay == null || monthDay.length() != 5) return String.valueOf(monthDay);
        return monthDay.substring(3) + "/" + monthDay.substring(0, 2);
    }
}
