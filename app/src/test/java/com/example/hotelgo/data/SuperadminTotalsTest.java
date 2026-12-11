package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;

import com.example.hotelgo.firestore.ReservaDto;
import com.example.hotelgo.model.Reservation;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

/** Reportes del superadmin: solo cuentan las reservas confirmadas o completadas. */
public class SuperadminTotalsTest {

    private static ReservaDto reserva(String code, int hotel, String estado, String in, String out, double total) {
        ReservaDto dto = new ReservaDto();
        dto.setCodigo(code);
        dto.setHotelId(hotel);
        dto.setEstado(estado);
        dto.setCheckIn(in);
        dto.setCheckOut(out);
        dto.setTotal(total);
        return dto;
    }

    @Test
    public void totalesPorPeriodoYHotel() {
        SuperadminReservationRepository.apply(Arrays.asList(
                reserva("HG-A", 1, Reservation.CONFIRMED, "2026-12-11", "2026-12-13", 100),
                reserva("HG-B", 2, Reservation.COMPLETED, "2026-12-01", "2026-12-02", 50),
                reserva("HG-C", 1, Reservation.CANCELLED, "2026-12-11", "2026-12-12", 999),
                reserva("HG-D", 1, Reservation.CONFIRMED, "2026-03-01", "2026-03-02", 10)));
        assertEquals(1, SuperadminReservationRepository.totals(0, "2026-12-11").count);
        assertEquals(150, SuperadminReservationRepository.totals(0, "2026-12").sales, 0.001);
        assertEquals(110, SuperadminReservationRepository.totals(1, "2026").sales, 0.001);
        assertEquals(1, SuperadminReservationRepository.staysOn(1, LocalDate.of(2026, 12, 12)));
        assertEquals(0, SuperadminReservationRepository.staysOn(1, LocalDate.of(2026, 12, 13)));
        SuperadminReservationRepository.apply(Collections.emptyList());
    }
}
