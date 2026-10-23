package com.example.hotelgo.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ProfileValidatorTest {

    // ---- nombres ----

    @Test
    public void name_aceptaNombresConTildesEspaciosYGuion() {
        assertNull(ProfileValidator.name("Harold", "tus nombres"));
        assertNull(ProfileValidator.name("María José", "tus nombres"));
        assertNull(ProfileValidator.name("Núñez-Quispe", "tus apellidos"));
        assertNull(ProfileValidator.name("O'Brien", "tus apellidos"));
        assertNull(ProfileValidator.name("  Ana  ", "tus nombres"));   // se recorta antes de validar
    }

    @Test
    public void name_rechazaVacioCortoYCaracteresInvalidos() {
        assertEquals("Ingresa tus nombres", ProfileValidator.name("", "tus nombres"));
        assertEquals("Ingresa tus nombres", ProfileValidator.name("   ", "tus nombres"));
        assertEquals("Ingresa tus apellidos", ProfileValidator.name(null, "tus apellidos"));
        assertEquals("Mínimo 2 letras", ProfileValidator.name("A", "tus nombres"));
        assertEquals("Solo letras y espacios", ProfileValidator.name("Harold3", "tus nombres"));
        assertEquals("Solo letras y espacios", ProfileValidator.name("12345", "tus nombres"));
        assertEquals("Solo letras y espacios", ProfileValidator.name("<b>x</b>", "tus nombres"));
    }

    // ---- correo ----

    @Test
    public void email_aceptaFormatosValidos() {
        assertNull(ProfileValidator.email("usuario3@example.com"));
        assertNull(ProfileValidator.email("a+b@example.com"));
        assertNull(ProfileValidator.email(" admin@kunturwasi.com.pe "));
    }

    @Test
    public void email_rechazaFormatosInvalidos() {
        assertEquals("Ingresa tu correo electrónico", ProfileValidator.email(""));
        assertEquals("Ingresa tu correo electrónico", ProfileValidator.email(null));
        assertEquals("Correo no válido", ProfileValidator.email("sin-arroba.com"));
        assertEquals("Correo no válido", ProfileValidator.email("a@b"));
        assertEquals("Correo no válido", ProfileValidator.email("a@b.c"));
        assertEquals("Correo no válido", ProfileValidator.email("a b@c.com"));
        assertEquals("Correo no válido", ProfileValidator.email("@dominio.com"));
    }

    // ---- teléfono ----

    @Test
    public void phone_aceptaSeparadoresComunes() {
        assertNull(ProfileValidator.phone("987654321"));
        assertNull(ProfileValidator.phone("987 654 321"));
        assertNull(ProfileValidator.phone("+51 987-654-321"));
        assertNull(ProfileValidator.phone("(084) 234567"));
    }

    @Test
    public void phone_rechazaVacioLetrasYLongitudFueraDeRango() {
        assertEquals("Ingresa tu teléfono", ProfileValidator.phone(""));
        assertEquals("Ingresa tu teléfono", ProfileValidator.phone(null));
        assertEquals("Solo números", ProfileValidator.phone("98765abc1"));
        assertNotNull(ProfileValidator.phone("123456"));              // 6 dígitos
        assertNull(ProfileValidator.phone("1234567"));                // 7 dígitos: mínimo
        assertNull(ProfileValidator.phone("123456789012345"));        // 15 dígitos: máximo
        assertNotNull(ProfileValidator.phone("1234567890123456"));    // 16 dígitos
    }

    // ---- domicilio ----

    @Test
    public void address_pideAlMenosCincoCaracteres() {
        assertNull(ProfileValidator.address("Av. Universitaria 1801, San Miguel"));
        assertNull(ProfileValidator.address("Jr. A"));
        assertNotNull(ProfileValidator.address(""));
        assertNotNull(ProfileValidator.address(null));
        assertNotNull(ProfileValidator.address("Av."));
        assertNotNull(ProfileValidator.address("    "));
    }
}
