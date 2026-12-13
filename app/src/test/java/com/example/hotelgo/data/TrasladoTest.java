package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.hotelgo.model.HotelService;

import org.junit.Test;
import java.util.Arrays;

public class TrasladoTest {

    private static HotelService traslado(double precio) {
        HotelService servicio = new HotelService(1, "Traslado al aeropuerto", "Traslado del hotel al aeropuerto",
                precio, true, 0, 0);
        servicio.setIconKey("plane");
        servicio.setAvailable(true);
        return servicio;
    }

    @Test
    public void esGratisCuandoLaReservaLlegaAlMinimo() {
        assertEquals(0, Traslado.costo(traslado(40), 500, 500), 0.001);
        assertEquals(0, Traslado.costo(traslado(40), 800, 500), 0.001);
    }

    @Test
    public void cobraElPrecioDelServicioCuandoNoAlcanzaElMinimo() {
        assertEquals(40, Traslado.costo(traslado(40), 499.99, 500), 0.001);
    }

    @Test
    public void sinMontoMinimoSiempreSeCobra() {
        assertEquals(40, Traslado.costo(traslado(40), 1000, 0), 0.001);
    }

    @Test
    public void unTrasladoDeshabilitadoNoSeOfrece() {
        HotelService servicio = traslado(40);
        servicio.setAvailable(false);
        assertEquals(Traslado.NO_DISPONIBLE, Traslado.costo(servicio, 1000, 0), 0.001);
    }

    @Test
    public void sinServicioNoSeOfrece() {
        assertEquals(Traslado.NO_DISPONIBLE, Traslado.costo(null, 1000, 0), 0.001);
    }

    @Test
    public void laLineaConservaElPrecioYElTrayecto() {
        String linea = Traslado.linea(true, 40);
        assertEquals("Traslado de llegada (S/ 40.00)", linea);
        assertEquals(40, Traslado.precioDe(linea), 0.001);
        assertEquals(linea, Traslado.cobrado(Arrays.asList("Spa", linea), true));
        assertNull(Traslado.cobrado(Arrays.asList("Spa", linea), false));
    }
}
