package com.example.hotelgo.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;

/**
 * Requerimiento: "no podrá registrar reservas cuyas fechas de alojamiento se superpongan" y
 * "chat/checkout solo con reserva activa (desde la confirmación hasta el checkout)".
 */
public class ReservationTest {

    private static Reservation reservation(String status, LocalDate in, LocalDate out) {
        return new Reservation(1, 1, 1, "2 Adultos", status, in, out, "HG-00001");
    }

    private static final LocalDate D10 = LocalDate.of(2026, 10, 10);
    private static final LocalDate D15 = LocalDate.of(2026, 10, 15);

    // ---- solapamiento de fechas ----

    @Test
    public void overlaps_detectaRangoQueSeCruzaPorAmbosLados() {
        Reservation r = reservation(Reservation.CONFIRMED, D10, D15);
        assertTrue(r.overlaps(LocalDate.of(2026, 10, 8), LocalDate.of(2026, 10, 12)));  // cruza el ingreso
        assertTrue(r.overlaps(LocalDate.of(2026, 10, 13), LocalDate.of(2026, 10, 20))); // cruza la salida
    }

    @Test
    public void overlaps_detectaRangoContenidoYRangoQueLoContiene() {
        Reservation r = reservation(Reservation.CONFIRMED, D10, D15);
        assertTrue(r.overlaps(LocalDate.of(2026, 10, 11), LocalDate.of(2026, 10, 13)));
        assertTrue(r.overlaps(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 30)));
        assertTrue(r.overlaps(D10, D15)); // mismas fechas
    }

    @Test
    public void overlaps_permiteSalirUnDiaYEntrarElMismoDia() {
        Reservation r = reservation(Reservation.CONFIRMED, D10, D15);
        // Salida el 15 y nueva entrada el 15: no se superponen
        assertFalse(r.overlaps(D15, LocalDate.of(2026, 10, 18)));
        // Nueva salida el 10 (día de ingreso de r): tampoco
        assertFalse(r.overlaps(LocalDate.of(2026, 10, 7), D10));
    }

    @Test
    public void overlaps_noDetectaRangosLejanos() {
        Reservation r = reservation(Reservation.CONFIRMED, D10, D15);
        assertFalse(r.overlaps(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5)));
        assertFalse(r.overlaps(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 5)));
    }

    // ---- reserva activa (habilita chat y checkout) ----

    @Test
    public void isActive_soloPendienteYConfirmada() {
        assertTrue(reservation(Reservation.PENDING, D10, D15).isActive());
        assertTrue(reservation(Reservation.CONFIRMED, D10, D15).isActive());
        assertFalse(reservation(Reservation.COMPLETED, D10, D15).isActive());
        assertFalse(reservation(Reservation.CANCELLED, D10, D15).isActive());
    }

    @Test
    public void canCheckout_requiereConfirmadaYEstadiaIniciada() {
        LocalDate today = LocalDate.now();
        assertTrue(reservation(Reservation.CONFIRMED, today.minusDays(1), today.plusDays(2)).canCheckout());
        assertTrue(reservation(Reservation.CONFIRMED, today, today.plusDays(2)).canCheckout());
        assertFalse("Aún no llegó", reservation(Reservation.CONFIRMED, today.plusDays(1), today.plusDays(3)).canCheckout());
        assertFalse("Pendiente de confirmar", reservation(Reservation.PENDING, today.minusDays(1), today.plusDays(2)).canCheckout());
        assertFalse("Ya completada", reservation(Reservation.COMPLETED, today.minusDays(5), today.minusDays(2)).canCheckout());
    }

    @Test
    public void setStatus_cancelarDejaLaReservaInactiva() {
        Reservation r = reservation(Reservation.CONFIRMED, D10, D15);
        r.setStatus(Reservation.CANCELLED);
        assertFalse(r.isActive());
        assertEquals("Cancelada", r.getStatusLabel());
    }

    // ---- noches y formato de fechas ----

    @Test
    public void getNights_cuentaLasNochesEntreIngresoYSalida() {
        assertEquals(5, reservation(Reservation.CONFIRMED, D10, D15).getNights());
        assertEquals(1, reservation(Reservation.CONFIRMED, D10, D10.plusDays(1)).getNights());
        // Cruce de mes
        assertEquals(4, reservation(Reservation.CONFIRMED, LocalDate.of(2026, 9, 29), LocalDate.of(2026, 10, 3)).getNights());
    }

    @Test
    public void formatRange_omiteElMesInicialSiEsElMismoMes() {
        assertEquals("23 – 26 Sep 2026", Reservation.formatRange(LocalDate.of(2026, 9, 23), LocalDate.of(2026, 9, 26)));
        assertEquals("30 Sep – 2 Oct 2026", Reservation.formatRange(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 10, 2)));
    }

    @Test
    public void formatLong_incluyeDiaDeLaSemanaEnEspanol() {
        // 23 de septiembre de 2026 es miércoles
        assertEquals("Mié, 23 Sep 2026", Reservation.formatLong(LocalDate.of(2026, 9, 23)));
        assertEquals("23 Sep", Reservation.formatShort(LocalDate.of(2026, 9, 23)));
    }
}
