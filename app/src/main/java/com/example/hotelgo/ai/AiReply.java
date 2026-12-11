package com.example.hotelgo.ai;

import androidx.annotation.NonNull;

import com.example.hotelgo.model.Hotel;

import java.util.ArrayList;
import java.util.List;

/** Respuesta visible del asistente, redactada en el celular a partir de resultados reales. */
public final class AiReply {

    public static final int MAX_RECOMMENDATIONS = 3;

    public final String text;
    public final List<Integer> hotelIds;

    private AiReply(String text, List<Integer> hotelIds) {
        this.text = text;
        this.hotelIds = hotelIds;
    }

    /** Estado de las fechas al momento de responder. */
    public enum Availability { NO_DATES, PENDING, CONFIRMED }

    @NonNull
    public static AiReply of(String location, int adults, int children, int pets, List<Hotel> results,
                             Availability availability, boolean catalogReady) {
        StringBuilder text = new StringBuilder("Busqué ");
        text.append(location.trim().isEmpty() ? "en todos los destinos" : "en " + location.trim());
        text.append(" para ").append(count(adults, "adulto", "adultos"))
                .append(", ").append(count(children, "niño", "niños"))
                .append(" y ").append(count(pets, "mascota", "mascotas")).append(". ");
        List<Integer> ids = new ArrayList<>();
        if (!catalogReady) {
            text.append("El catálogo todavía se está cargando; vuelve a preguntarme en unos segundos.");
            return new AiReply(text.toString(), ids);
        }
        if (results.isEmpty()) {
            text.append("No encontré hoteles que cumplan esos criterios. Puedes cambiar la zona o los huéspedes.");
            return new AiReply(text.toString(), ids);
        }
        for (Hotel h : results) {
            if (ids.size() == MAX_RECOMMENDATIONS) break;
            ids.add(h.getId());
        }
        text.append(results.size() == 1 ? "Encontré 1 hotel." : "Encontré " + results.size() + " hoteles.");
        if (availability == Availability.NO_DATES) {
            text.append(" Coincide con la capacidad publicada; elige fechas para comprobar disponibilidad.");
        } else if (availability == Availability.PENDING) {
            text.append(" Aún estoy comprobando la disponibilidad de tus fechas.");
        } else {
            text.append(" Con habitaciones libres en tus fechas.");
        }
        return new AiReply(text.toString(), ids);
    }

    private static String count(int n, String one, String many) {
        return n + " " + (n == 1 ? one : many);
    }
}
