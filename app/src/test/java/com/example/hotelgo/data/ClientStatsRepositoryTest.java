package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Reservation;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Pruebas de las estadísticas del cliente con fechas fijas (no dependen del día en que se ejecuten). */
public class ClientStatsRepositoryTest {

    private static final double DELTA = 0.01;

    private static Reservation reservation(int id, int hotelId, int roomId, String status,
                                           LocalDate checkIn, LocalDate checkOut, double total) {
        Reservation r = new Reservation(id, hotelId, roomId, "2 Adultos", status, checkIn, checkOut, "HG-" + id);
        r.setTotal(total);
        return r;
    }

    /** Los hoteles ya no son datos fijos de la app (vienen de Firestore): la prueba carga los suyos. */
    @Before
    public void cargarHoteles() {
        HotelRepository.replaceAllForTest(Arrays.asList(
                new Hotel(2, "Hotel Dos", "Cusco", 4.5f, 10, "", "", 0, -13.5, -71.9),
                new Hotel(5, "Hotel Cinco", "Cusco", 4.5f, 10, "", "", 0, -13.5, -71.9),
                new Hotel(8, "Hotel Ocho", "Lima", 4.5f, 10, "", "", 0, -12.1, -77.0)));
    }

    @After
    public void limpiarHoteles() {
        HotelRepository.replaceAllForTest(Collections.emptyList());
    }

    private static List<Reservation> sample() {
        return Arrays.asList(
                // Completadas: salen en septiembre y en junio de 2026
                reservation(1, 2, 1, Reservation.COMPLETED, LocalDate.of(2026, 9, 10), LocalDate.of(2026, 9, 12), 590.0),
                reservation(2, 8, 3, Reservation.COMPLETED, LocalDate.of(2026, 6, 20), LocalDate.of(2026, 6, 23), 1062.0),
                // Cancelada: no cuenta ni como gasto ni como noches
                reservation(3, 5, 2, Reservation.CANCELLED, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 3), 400.0),
                // Próxima: cuenta como noches reservadas, no como gasto
                reservation(4, 2, 1, Reservation.CONFIRMED, LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 7), 590.0));
    }

    @Test
    public void totalOf_usaElTotalGuardadoEnLaReserva() {
        assertEquals(590.0, ClientStatsRepository.totalOf(sample().get(0)), DELTA);
    }

    @Test
    public void totalOf_sinTotalNiHabitacionConocida_esCero() {
        Reservation r = reservation(9, 2, 999, Reservation.COMPLETED,
                LocalDate.of(2026, 9, 10), LocalDate.of(2026, 9, 12), 0);
        assertEquals(0.0, ClientStatsRepository.totalOf(r), DELTA);
    }

    @Test
    public void spendingByMonth_devuelveLosMesesPedidosTerminandoEnElUltimo() {
        ClientStatsRepository.Series series =
                ClientStatsRepository.spendingByMonth(sample(), YearMonth.of(2026, 10), 12);

        assertEquals(12, series.labels.size());
        assertEquals(12, series.values.size());
        assertEquals("Nov", series.labels.get(0));   // noviembre de 2025
        assertEquals("Oct", series.labels.get(11));  // octubre de 2026
    }

    @Test
    public void spendingByMonth_sumaSoloCompletadasEnSuMesDeSalida() {
        List<Reservation> reservations = sample();
        ClientStatsRepository.Series series =
                ClientStatsRepository.spendingByMonth(reservations, YearMonth.of(2026, 10), 12);

        // Oct-2026 es el índice 11: Sep = 10, Jun = 7
        assertEquals(ClientStatsRepository.totalOf(reservations.get(0)), series.values.get(10), DELTA);
        assertEquals(ClientStatsRepository.totalOf(reservations.get(1)), series.values.get(7), DELTA);
        // La cancelada (sept.) y la próxima (nov.) no suman gasto
        double total = 0;
        for (float v : series.values) total += v;
        assertEquals(ClientStatsRepository.totalOf(reservations.get(0))
                + ClientStatsRepository.totalOf(reservations.get(1)), total, DELTA);
    }

    @Test
    public void spendingByMonth_ignoraEstadiasFueraDeLaVentana() {
        ClientStatsRepository.Series series =
                ClientStatsRepository.spendingByMonth(sample(), YearMonth.of(2026, 10), 3); // ago, sep, oct

        double total = 0;
        for (float v : series.values) total += v;
        assertEquals(ClientStatsRepository.totalOf(sample().get(0)), total, DELTA); // solo la de septiembre
    }

    @Test
    public void nightsByHotel_excluyeCanceladasYOrdenaDeMayorAMenor() {
        ClientStatsRepository.Series series = ClientStatsRepository.nightsByHotel(sample());

        // Hotel 2: 2 noches + 2 noches (completada y próxima) = 4; hotel 8: 3 noches; hotel 5 (cancelada) no aparece
        assertEquals(2, series.labels.size());
        assertEquals(HotelRepository.findById(2).getName(), series.labels.get(0));
        assertEquals(4f, series.values.get(0), 0f);
        assertEquals(HotelRepository.findById(8).getName(), series.labels.get(1));
        assertEquals(3f, series.values.get(1), 0f);
        assertTrue(series.values.get(0) >= series.values.get(1));
    }

    @Test
    public void summary_cuentaSoloEstadiasCompletadas() {
        List<Reservation> reservations = sample();
        ClientStatsRepository.Summary summary = ClientStatsRepository.summary(reservations);

        assertEquals(2, summary.completedStays);
        assertEquals(5, summary.nights); // 2 + 3
        assertEquals(ClientStatsRepository.totalOf(reservations.get(0))
                + ClientStatsRepository.totalOf(reservations.get(1)), summary.totalSpent, DELTA);
    }

    @Test
    public void sinReservas_devuelveSeriesVaciasYTotalesEnCero() {
        List<Reservation> none = Arrays.asList();
        assertTrue(ClientStatsRepository.nightsByHotel(none).labels.isEmpty());
        assertEquals(0, ClientStatsRepository.summary(none).completedStays);
        assertEquals(0.0, ClientStatsRepository.summary(none).totalSpent, DELTA);
    }
}
