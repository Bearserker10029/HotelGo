package com.example.hotelgo.payment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class CardValidatorTest {

    // ---- número: exactamente 16 dígitos ----

    @Test
    public void number_aceptaExactamente16DigitosConOSinEspacios() {
        assertNull(CardValidator.number("4111111111111111"));
        assertNull(CardValidator.number("4111 1111 1111 1111"));
        assertNull(CardValidator.number("5555-5555-5555-4444"));
    }

    @Test
    public void number_rechazaMenosOMasDe16Digitos() {
        assertEquals("La tarjeta debe tener 16 dígitos", CardValidator.number("411111111111111"));   // 15
        assertEquals("La tarjeta debe tener 16 dígitos", CardValidator.number("41111111111111111")); // 17
        assertEquals("La tarjeta debe tener 16 dígitos", CardValidator.number("4111 1111"));
    }

    @Test
    public void number_rechazaVacioYTextoSinDigitos() {
        assertEquals("Ingresa el número de tarjeta", CardValidator.number(""));
        assertEquals("Ingresa el número de tarjeta", CardValidator.number(null));
        assertEquals("Ingresa el número de tarjeta", CardValidator.number("abcd"));
    }

    @Test
    public void formatNumber_agrupaDeCuatroEnCuatroYCortaEn16() {
        assertEquals("4", CardValidator.formatNumber("4"));
        assertEquals("4111", CardValidator.formatNumber("4111"));
        assertEquals("4111 1", CardValidator.formatNumber("41111"));
        assertEquals("4111 1111 1111 1111", CardValidator.formatNumber("4111111111111111"));
        assertEquals("4111 1111 1111 1111", CardValidator.formatNumber("41111111111111119999"));
        assertEquals("4111 1111", CardValidator.formatNumber("4111-1111 abc"));
        assertEquals("", CardValidator.formatNumber(null));
    }

    // ---- CVV ----

    @Test
    public void cvv_aceptaTresOCuatroDigitos() {
        assertNull(CardValidator.cvv("123"));
        assertNull(CardValidator.cvv("1234"));
        assertNotNull(CardValidator.cvv("12"));
        assertNotNull(CardValidator.cvv("12345"));
        assertEquals("Ingresa el CVV", CardValidator.cvv(""));
    }
}
