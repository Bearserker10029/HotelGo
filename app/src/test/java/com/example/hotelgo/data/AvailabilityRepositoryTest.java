package com.example.hotelgo.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

/** Ocupación por fechas: decide qué habitaciones y hoteles se muestran como disponibles. */
public class AvailabilityRepositoryTest {

    private static final LocalDate IN = LocalDate.of(2026, 12, 10);
    private static final LocalDate OUT = LocalDate.of(2026, 12, 13);

    /** apply() solo acepta el resultado de las fechas pedidas: se fijan sin llamar a Firestore. */
    private static void fijarFechas(LocalDate in, LocalDate out) throws Exception {
        java.lang.reflect.Field fIn = AvailabilityRepository.class.getDeclaredField("checkIn");
        java.lang.reflect.Field fOut = AvailabilityRepository.class.getDeclaredField("checkOut");
        fIn.setAccessible(true);
        fOut.setAccessible(true);
        fIn.set(null, in);
        fOut.set(null, out);
    }

    @Test
    public void habitacionConUnaNocheOcupada_noEstaLibre() throws Exception {
        fijarFechas(IN, OUT);
        AvailabilityRepository.apply(IN, OUT, Arrays.asList(new int[]{2, 5}, new int[]{2, 5}, new int[]{3, 1}));
        assertTrue(AvailabilityRepository.isReady(IN, OUT));
        assertFalse(AvailabilityRepository.isRoomFree(2, 5));
        assertTrue(AvailabilityRepository.isRoomFree(2, 6));   // otra habitación del mismo hotel
        assertFalse(AvailabilityRepository.isRoomFree(3, 1));
        assertTrue(AvailabilityRepository.isRoomFree(4, 5));   // mismo número de habitación, otro hotel
    }

    @Test
    public void resultadoDeFechasViejas_seDescarta() throws Exception {
        fijarFechas(IN, OUT);
        AvailabilityRepository.apply(IN, OUT, Collections.emptyList());
        LocalDate otraSalida = OUT.plusDays(1);
        fijarFechas(IN, otraSalida); // el cliente cambió de fechas antes de que llegara la respuesta
        AvailabilityRepository.apply(IN, OUT, Collections.singletonList(new int[]{2, 5}));
        assertFalse(AvailabilityRepository.isReady(IN, OUT));
    }
}
