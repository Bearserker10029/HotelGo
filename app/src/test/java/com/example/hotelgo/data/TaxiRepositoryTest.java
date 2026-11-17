package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.model.Airport;

import org.junit.Test;

import java.util.List;

/** Destinos del taxi: aeropuertos calculados con la ubicación del hotel. */
public class TaxiRepositoryTest {

    @Test
    public void hotelEnCusco_ofreceLosDosAeropuertosDeCuscoPrimeroElMasCercano() {
        List<Airport> airports = TaxiRepository.airportsNear(-13.5147, -71.9754); // Plaza de Armas, Cusco
        assertEquals(2, airports.size());
        assertEquals("CUZ", airports.get(0).getCode());
        assertEquals("AICC", airports.get(1).getCode());
    }

    @Test
    public void hotelEnParacas_ofrecePiscoYLima() {
        List<Airport> airports = TaxiRepository.airportsNear(-13.8331, -76.2502);
        assertEquals("PIO", airports.get(0).getCode());
        boolean hasLima = false;
        for (Airport a : airports) hasLima |= "LIM".equals(a.getCode());
        assertTrue(hasLima);
    }

    @Test
    public void hotelLejosDeTodo_ofreceAlMenosElMasCercano() {
        List<Airport> airports = TaxiRepository.airportsNear(-9.0, -74.0); // selva central, lejos de la lista
        assertEquals(1, airports.size());
    }

    @Test
    public void hotelSinUbicacion_noOfreceDestinos() {
        assertTrue(TaxiRepository.airportsNear(0, 0).isEmpty());
    }

    @Test
    public void elTextoDeDistanciaIncluyeKmYDuracion() {
        String distance = TaxiRepository.airportsNear(-13.5147, -71.9754).get(0).getDistance();
        assertTrue(distance, distance.contains("km"));
        assertTrue(distance, distance.contains("min") || distance.contains("h"));
        assertFalse(distance.isEmpty());
    }
}
