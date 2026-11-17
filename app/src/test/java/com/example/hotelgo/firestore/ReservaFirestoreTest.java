package com.example.hotelgo.firestore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.List;

/** Noches que ocupa una reserva: son las que se bloquean en la colección "ocupacion". */
public class ReservaFirestoreTest {

    @Test
    public void noches_vanDelCheckInAlDiaAnteriorAlCheckOut() {
        List<LocalDate> noches = ReservaFirestore.noches(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2));
        assertEquals(3, noches.size());
        assertEquals(LocalDate.of(2026, 12, 30), noches.get(0));
        assertEquals(LocalDate.of(2027, 1, 1), noches.get(2));
    }

    @Test
    public void reservasQueSeCruzan_compartenAlMenosUnaNoche() {
        // A: 10→13 y B: 12→15 se cruzan la noche del 12
        List<LocalDate> a = ReservaFirestore.noches(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13));
        List<LocalDate> b = ReservaFirestore.noches(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 15));
        a.retainAll(b);
        assertEquals(1, a.size());
    }

    @Test
    public void salidaYEntradaElMismoDia_noSeCruzan() {
        // A sale el 13 y B entra el 13: la habitación queda libre esa noche para B
        List<LocalDate> a = ReservaFirestore.noches(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13));
        List<LocalDate> b = ReservaFirestore.noches(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 15));
        a.retainAll(b);
        assertTrue(a.isEmpty());
    }

    @Test
    public void idOcupacion_distingueHotelHabitacionYFecha() {
        LocalDate d = LocalDate.of(2026, 12, 10);
        assertEquals("h2_r1_2026-12-10", ReservaFirestore.idOcupacion(2, 1, d));
        assertNotEquals(ReservaFirestore.idOcupacion(2, 1, d), ReservaFirestore.idOcupacion(3, 1, d));
        assertNotEquals(ReservaFirestore.idOcupacion(2, 1, d), ReservaFirestore.idOcupacion(2, 4, d));
    }
}
