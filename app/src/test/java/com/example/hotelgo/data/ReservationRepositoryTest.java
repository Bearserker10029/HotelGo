package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** El código de reserva es el id del documento y del chat: no puede repetirse entre clientes. */
public class ReservationRepositoryTest {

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
}
