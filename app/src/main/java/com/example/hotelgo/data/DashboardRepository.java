package com.example.hotelgo.data;

import com.example.hotelgo.model.ActivityItem;
import com.example.hotelgo.model.Booking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Actividad reciente del hotel del admin, armada con sus reservas (la más nueva primero). */
public final class DashboardRepository {
    private static final int MAX = 12;

    private DashboardRepository() {}

    public static List<ActivityItem> getRecentActivity() {
        List<Booking> reservas = new ArrayList<>(BookingRepository.getAll());
        Collections.sort(reservas, new Comparator<Booking>() {
            @Override public int compare(Booking a, Booking b) {
                return Long.compare(b.getActualizadoEn(), a.getActualizadoEn());
            }
        });
        List<ActivityItem> lista = new ArrayList<>();
        for (Booking b : reservas) {
            if (lista.size() >= MAX) break;
            if (b.getActualizadoEn() <= 0) continue; // reservas viejas sin fecha de cambio
            String estado = b.getEstado();
            String tipo;
            String titulo;
            if (BookingRepository.CANCELLED.equals(estado)) {
                tipo = ActivityItem.TIPO_CANCEL;
                titulo = "Reserva cancelada";
            } else if (b.getCheckinEn() > 0 && BookingRepository.CONFIRMED.equals(estado)) {
                tipo = ActivityItem.TIPO_CHECKIN;
                titulo = "Check-in registrado";
            } else if (BookingRepository.COMPLETED.equals(estado)) {
                tipo = ActivityItem.TIPO_CHECKIN;
                titulo = "Estadía completada";
            } else if (BookingRepository.PENDING.equals(estado)) {
                tipo = ActivityItem.TIPO_RESERVA;
                titulo = "Nueva reserva por confirmar";
            } else {
                tipo = ActivityItem.TIPO_RESERVA;
                titulo = "Reserva confirmada";
            }
            String detalle = b.getHuesped() + " · " + b.getHabitacion() + " · " + b.getFechaCheckin()
                    + " – " + b.getFechaCheckout() + " (" + b.getCodigo() + ")";
            lista.add(new ActivityItem(tipo, titulo, detalle, haceCuanto(b.getActualizadoEn())));
        }
        return lista;
    }

    private static String haceCuanto(long momento) {
        long minutos = Math.max(0, (System.currentTimeMillis() - momento) / 60000);
        if (minutos < 1) return "Ahora mismo";
        if (minutos < 60) return "Hace " + minutos + " min";
        long horas = minutos / 60;
        if (horas < 24) return "Hace " + horas + (horas == 1 ? " hora" : " horas");
        long dias = horas / 24;
        return "Hace " + dias + (dias == 1 ? " día" : " días");
    }
}
