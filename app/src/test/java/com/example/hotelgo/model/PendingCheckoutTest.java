package com.example.hotelgo.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Requerimiento: al checkout el admin cobra la tarjeta registrada y puede añadir cobros adicionales
 * (por daños); todo cobro adicional registra monto, motivo y observación.
 */
public class PendingCheckoutTest {

    private static final double DELTA = 0.001;

    private static PendingCheckout checkout(double stayAmount) {
        return new PendingCheckout(1, "Harold Cueva", "Doble Superior", "HG-12345", stayAmount,
                "Visa •••• 4242", true, 5, "Todo excelente");
    }

    @Test
    public void sinCobrosAdicionales_elTotalEsElMontoDeLaEstadia() {
        PendingCheckout c = checkout(885.00);
        assertEquals(0.0, c.getExtrasTotal(), DELTA);
        assertEquals(885.00, c.getTotal(), DELTA);
        assertFalse(c.isCharged());
    }

    @Test
    public void getTotal_sumaLaEstadiaMasTodosLosCobrosAdicionales() {
        PendingCheckout c = checkout(885.00);
        c.getExtraCharges().add(new ExtraCharge(120.50, "Daño", "Mancha en la alfombra"));
        c.getExtraCharges().add(new ExtraCharge(30.00, "Minibar", "Dos bebidas"));

        assertEquals(150.50, c.getExtrasTotal(), DELTA);
        assertEquals(1035.50, c.getTotal(), DELTA);
    }

    @Test
    public void extraCharge_guardaMontoMotivoYObservacion() {
        ExtraCharge charge = new ExtraCharge(75.0, "Daño en el espejo", "Se rompió durante la estadía");
        assertEquals(75.0, charge.getAmount(), DELTA);
        assertEquals("Daño en el espejo", charge.getReason());
        assertEquals("Se rompió durante la estadía", charge.getObservation());
    }

    @Test
    public void setCharged_marcaElCobroComoRealizado() {
        PendingCheckout c = checkout(500.0);
        c.setCharged(true);
        assertTrue(c.isCharged());
    }

    @Test
    public void checkoutDesdeLaApp_traeValoracionYObservaciones() {
        PendingCheckout c = checkout(500.0);
        assertTrue(c.isFromApp());
        assertEquals(5, c.getRating());
        assertEquals("Todo excelente", c.getObservations());
    }
}
