package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.firestore.ReservaDto;
import com.example.hotelgo.model.Reservation;

import org.junit.After;
import org.junit.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** El código de reserva es el id del documento y del chat: no puede repetirse entre clientes. */
public class ReservationRepositoryTest {

    @After
    public void limpiar() {
        ReservationRepository.reset();
    }

    @Test
    public void newCode_tieneFormatoHG_SeisCaracteres() {
        String code = ReservationRepository.newCode();
        assertTrue(code, code.matches("HG-[A-HJ-NP-Z2-9]{6}"));
    }

    @Test
    public void newCode_noSeRepiteEnMilCodigos() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) codes.add(ReservationRepository.newCode());
        assertEquals(1000, codes.size());
    }

    private static ReservaDto reserva(String codigo, int hotelId) {
        ReservaDto dto = new ReservaDto();
        dto.setCodigo(codigo);
        dto.setHotelId(hotelId);
        dto.setHabitacionId(1);
        dto.setHuespedes("2");
        dto.setEstado(Reservation.CONFIRMED); // nunca Completed/Cancelled: eso liberaría noches en Firestore
        dto.setCheckIn("2026-01-10");
        dto.setCheckOut("2026-01-12");
        dto.setClienteUid("uid-" + codigo);
        return dto;
    }

    /**
     * Aislamiento entre dos clientes: si el celular cambia de cuenta, applyRemote (ya con el conjunto remoto
     * de la cuenta nueva) no debe seguir mostrando las reservas de la cuenta anterior. Antes solo agregaba o
     * actualizaba por código, nunca quitaba lo que ya no estaba en el conjunto remoto.
     */
    @Test
    public void applyRemote_alCambiarDeCuenta_noConservaReservaDeLaCuentaAnterior() {
        ReservationRepository.applyRemote(Collections.singletonList(reserva("HG-AAAAAA", 1)), null);
        assertEquals(1, ReservationRepository.get(false).size());
        assertEquals("HG-AAAAAA", ReservationRepository.get(false).get(0).getCode());

        // Cambio de cuenta: el nuevo cliente no tiene ninguna reserva en Firestore
        ReservationRepository.applyRemote(Collections.emptyList(), null);

        assertEquals(0, ReservationRepository.get(false).size());
    }

    @Test
    public void applyRemote_reemplazaElConjuntoPorElDeLaCuentaActual() {
        ReservationRepository.applyRemote(Collections.singletonList(reserva("HG-AAAAAA", 1)), null);

        ReservationRepository.applyRemote(Collections.singletonList(reserva("HG-BBBBBB", 2)), null);

        List<Reservation> actuales = ReservationRepository.get(false);
        assertEquals(1, actuales.size());
        assertEquals("HG-BBBBBB", actuales.get(0).getCode());
    }
}
