package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import java.util.Arrays;

public class TrasladoTest {
    @Test
    public void laLineaConservaElPrecioYElTrayecto() {
        String linea = Traslado.linea(true, 40);
        assertEquals("Traslado de llegada (S/ 40.00)", linea);
        assertEquals(40, Traslado.precioDe(linea), 0.001);
        assertEquals(linea, Traslado.cobrado(Arrays.asList("Spa", linea), true));
        assertNull(Traslado.cobrado(Arrays.asList("Spa", linea), false));
    }
}
