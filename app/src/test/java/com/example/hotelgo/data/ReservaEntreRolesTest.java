package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.hotelgo.firestore.ReservaDto;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.model.SuperadminReservation;

import org.junit.Test;

import java.util.Arrays;

/**
 * Una misma reserva de Firestore vista por el admin del hotel y por el superadmin: el código, el hotel y el
 * estado tienen que coincidir con lo que ve el cliente.
 */
public class ReservaEntreRolesTest {

    private static ReservaDto reserva(String codigo, String estado) {
        ReservaDto dto = new ReservaDto();
        dto.setCodigo(codigo);
        dto.setHotelId(7);
        dto.setHabitacionId(3);
        dto.setHabitacion("Suite 301");
        dto.setHuesped("Ana Pérez");
        dto.setTelefono("999888777");
        dto.setHuespedes("2 Adultos");
        dto.setEstado(estado);
        dto.setCheckIn("2026-12-10");
        dto.setCheckOut("2026-12-13");
        dto.setTotal(1062.0);
        return dto;
    }

    @Test
    public void admin_veElMismoCodigoHuespedYTotal() {
        Booking b = BookingRepository.toBooking(reserva("HG-K7Q2MX", Reservation.CONFIRMED));
        assertEquals("HG-K7Q2MX", b.getCodigo());
        assertEquals("Ana Pérez", b.getHuesped());
        assertEquals("Suite 301", b.getHabitacion());
        assertEquals("2026-12-10", b.getFechaCheckinIso());
        assertEquals(1062.0, b.getTotal(), 0.001);
        assertEquals(BookingRepository.CONFIRMED, b.getEstado());
    }

    @Test
    public void estados_seTraducenIdaYVueltaEntreClienteYAdmin() {
        for (String estado : Arrays.asList(Reservation.PENDING, Reservation.CONFIRMED,
                Reservation.CANCELLED, Reservation.COMPLETED)) {
            String admin = BookingRepository.toAdminStatus(estado);
            assertEquals(estado, BookingRepository.toReservationStatus(admin));
        }
    }

    @Test
    public void admin_idEstableParaElMismoCodigo() {
        assertEquals(BookingRepository.idFor("HG-K7Q2MX"), BookingRepository.idFor("HG-K7Q2MX"));
    }

    @Test
    public void admin_ignoraDocumentosIncompletos() {
        ReservaDto dto = reserva("HG-AAAAAA", Reservation.CONFIRMED);
        dto.setCheckIn(null);
        assertNull(BookingRepository.toBooking(dto));
    }

    @Test
    public void superadmin_veElMismoCodigoHotelYEstado() {
        SuperadminReservation r = SuperadminReservationRepository.toReservation(reserva("HG-K7Q2MX", Reservation.CANCELLED));
        assertEquals("HG-K7Q2MX", r.getReservationCode());
        assertEquals(7, r.getHotelId());
        assertEquals("Ana Pérez", r.getGuestName());
        assertEquals(SuperadminReservation.STATUS_CANCELLED, r.getStatusCode());
    }

    @Test
    public void superadmin_listaPorHotel() {
        SuperadminReservationRepository.apply(Arrays.asList(reserva("HG-AAAAAA", Reservation.CONFIRMED),
                reserva("HG-BBBBBB", Reservation.PENDING)));
        assertEquals(2, SuperadminReservationRepository.getByHotel(7).size());
        assertEquals(0, SuperadminReservationRepository.getByHotel(8).size());
        SuperadminReservationRepository.apply(Arrays.asList());
    }

    private static com.example.hotelgo.model.Hotel hotelDePrueba() {
        return new com.example.hotelgo.model.Hotel(7, "Hotel Siete", "Cusco", 4.5f, 1, "", "", 0, -13.5, -71.9);
    }

    @Test
    public void taxi_usaElCodigoDeLaReserva() {
        assertEquals("HG-K7Q2MX", TaxiRepository.newService(hotelDePrueba(), null, "HG-K7Q2MX").getCode());
        String sinReserva = TaxiRepository.newService(hotelDePrueba(), null, null).getCode();
        assertEquals(true, sinReserva.matches("TX-[A-HJ-NP-Z2-9]{6}"));
    }

    @Test
    public void taxi_reconoceElAeropuertoQueGuardaLaApi() {
        assertEquals("LIM", TaxiRepository.airportCodeForName("Aeropuerto Internacional Jorge Chávez"));
        assertEquals("", TaxiRepository.airportCodeForName("Aeropuerto desconocido"));
    }
}
