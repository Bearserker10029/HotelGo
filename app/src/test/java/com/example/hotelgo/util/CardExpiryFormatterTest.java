package com.example.hotelgo.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.YearMonth;

/** La "/" del vencimiento aparece sola y se puede borrar para corregir el mes. */
public class CardExpiryFormatterTest {

    @Test
    public void alEscribirElMes_agregaLaBarra() {
        assertEquals("1", CardExpiryFormatter.format("1", false));
        assertEquals("12/", CardExpiryFormatter.format("12", false));
        assertEquals("12/2", CardExpiryFormatter.format("12/2", false));
        assertEquals("12/27", CardExpiryFormatter.format("12/27", false));
    }

    @Test
    public void numerosSeguidosSinBarra_seFormatean() {
        assertEquals("08/29", CardExpiryFormatter.format("0829", false));
        assertEquals("08/29", CardExpiryFormatter.format("08299", false)); // máximo 4 dígitos
    }

    @Test
    public void primerDigitoMayorAUno_completaConCero() {
        assertEquals("04/", CardExpiryFormatter.format("4", false));
    }

    @Test
    public void alBorrarLaBarra_quedaElMesParaCorregirlo() {
        assertEquals("12", CardExpiryFormatter.format("12", true));
        assertEquals("1", CardExpiryFormatter.format("1", true));
        assertEquals("", CardExpiryFormatter.format("", true));
    }

    @Test
    public void validacion() {
        YearMonth nov2026 = YearMonth.of(2026, 11);
        assertNull(CardExpiryFormatter.validate("11/26", nov2026));
        assertNull(CardExpiryFormatter.validate("01/30", nov2026));
        assertNotNull(CardExpiryFormatter.validate("10/26", nov2026)); // vencida
        assertNotNull(CardExpiryFormatter.validate("13/27", nov2026)); // mes inválido
        assertNotNull(CardExpiryFormatter.validate("1/27", nov2026));  // incompleta
    }
}
