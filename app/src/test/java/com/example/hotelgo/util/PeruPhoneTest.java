package com.example.hotelgo.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class PeruPhoneTest {

    @Test
    public void vacioEsValidoPorqueEsOpcional() {
        assertNull(PeruPhone.validar(""));
        assertNull(PeruPhone.validar("   "));
        assertNull(PeruPhone.validar(null));
    }

    @Test
    public void aceptaCelularesYFijosDelPeru() {
        assertNull(PeruPhone.validar("984 123 456"));
        assertNull(PeruPhone.validar("+51 984 123 456"));
        assertNull(PeruPhone.validar("0051984123456"));
        assertNull(PeruPhone.validar("084123456"));
        assertNull(PeruPhone.validar("(084) 123-456"));
        assertNull(PeruPhone.validar("84 123456"));
        assertNull(PeruPhone.validar("01 2347821"));
        assertNull(PeruPhone.validar("012347821"));
    }

    @Test
    public void rechazaLoQueNoEsTelefonoPeruano() {
        assertNotNull(PeruPhone.validar("333333333366333")); // 15 dígitos
        assertNotNull(PeruPhone.validar("123456"));           // muy corto
        assertNotNull(PeruPhone.validar("884123456"));        // celular que no empieza con 9
        assertNotNull(PeruPhone.validar("9841234567"));       // 10 dígitos
        assertNotNull(PeruPhone.validar("098412345"));        // fijo con código inválido
        assertNotNull(PeruPhone.validar("abc123456"));
        assertNotNull(PeruPhone.validar("98+4123456"));       // + en medio
    }

    @Test
    public void rechazaNumerosFalsos() {
        assertNotNull(PeruPhone.validar("999999999"));
        assertNotNull(PeruPhone.validar("987654321"));
        assertNotNull(PeruPhone.validar("912345678"));
        assertNotNull(PeruPhone.validar("999999912"));
    }

    @Test
    public void normalizaQuitandoSeparadoresYPrefijo() {
        assertEquals("984123456", PeruPhone.normalizar("+51 984-123-456"));
        assertEquals("084123456", PeruPhone.normalizar("(084) 123 456"));
        assertEquals("984123456", PeruPhone.normalizar("0051 984 123 456"));
    }
}
