package com.example.hotelgo.model;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Requerimiento: estados del servicio de taxi SOLICITADO, ASIGNADO, EN CAMINO, EN TRASLADO y FINALIZADO;
 * al asignar taxista el cliente ve sus datos, vehículo y valoración.
 */
public class TaxiServiceTest {

    private static TaxiService newService() {
        return new TaxiService("TX-2026-0001", null, null);
    }

    @Test
    public void estados_estanEnElOrdenDelEnunciado() {
        assertArrayEquals(
                new String[]{"SOLICITADO", "ASIGNADO", "EN CAMINO", "EN TRASLADO", "FINALIZADO"},
                TaxiService.STATES);
    }

    @Test
    public void unServicioNuevoNaceSolicitadoYSinTaxista() {
        TaxiService service = newService();
        assertEquals(TaxiService.SOLICITADO, service.getStatus());
        assertEquals(0, service.getStep());
        assertFalse(service.hasDriver());
        assertNull(service.getDriverName());
    }

    @Test
    public void getStep_avanzaUnoPorCadaEstado() {
        TaxiService service = newService();
        for (int i = 0; i < TaxiService.STATES.length; i++) {
            service.setStatus(TaxiService.STATES[i]);
            assertEquals(i, service.getStep());
        }
    }

    @Test
    public void getStep_unEstadoDesconocidoVuelveAlPrimerPaso() {
        TaxiService service = newService();
        service.setStatus("CANCELADO");
        assertEquals(0, service.getStep());
    }

    @Test
    public void assignDriver_guardaLosDatosQueVeElCliente() {
        TaxiService service = newService();
        service.assignDriver("Carlos Quispe", 0, 4.9f, "Toyota Yaris Blanco", "V2C-452", "987654321");

        assertTrue(service.hasDriver());
        assertEquals("Carlos Quispe", service.getDriverName());
        assertEquals(4.9f, service.getDriverRating(), 0.001f);
        assertEquals("Toyota Yaris Blanco", service.getVehicle());
        assertEquals("V2C-452", service.getPlate());
        assertEquals("987654321", service.getDriverPhone());
    }
}
