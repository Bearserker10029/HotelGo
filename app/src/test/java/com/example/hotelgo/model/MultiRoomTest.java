package com.example.hotelgo.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;

public class MultiRoomTest {

    private static Reservation reserva(int roomId) {
        return new Reservation(1, 7, roomId, "2 huéspedes", Reservation.PENDING,
                LocalDate.of(2026, 11, 18), LocalDate.of(2026, 11, 25), "HG-TEST01");
    }

    @Test
    public void reservaAntiguaTieneUnaSolaHabitacion() {
        Reservation r = reserva(11);
        assertEquals(Arrays.asList(11), r.getRoomIds());
        assertEquals(11, r.getRoomId());
    }

    @Test
    public void reservaConVariasHabitacionesGuardaTodasYLaPrimeraEsLaPrincipal() {
        Reservation r = reserva(11);
        r.setRoomIds(Arrays.asList(22, 33, 44));
        assertEquals(Arrays.asList(22, 33, 44), r.getRoomIds());
        assertEquals(22, r.getRoomId());
    }

    @Test
    public void estadoEfectivoDeLaHabitacion() {
        Room room = new Room("CA-101", "Simple", "S/ 190.00", "available");
        assertEquals("available", room.getEstadoEfectivo());

        room.setReservedToday(true); // reserva pendiente
        assertEquals("reserved", room.getEstadoEfectivo());
        assertTrue(room.coincideConFiltro("occupied")); // "Ocupadas" incluye las reservadas
        assertFalse(room.coincideConFiltro("available"));

        room.setOccupiedToday(true); // el admin confirmó
        assertEquals("occupied", room.getEstadoEfectivo());

        room.setEstado("maintenance"); // mantenimiento manda sobre todo
        assertEquals("maintenance", room.getEstadoEfectivo());
        assertFalse(room.coincideConFiltro("occupied"));
        assertTrue(room.coincideConFiltro("all"));
    }
}
