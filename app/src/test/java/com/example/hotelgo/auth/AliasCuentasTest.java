package com.example.hotelgo.auth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AliasCuentasTest {
    @Test
    public void nombreConTildeYMayusculasResuelveElCorreo() {
        assertEquals("usuario12@example.com", AliasCuentas.resolver("  Juan Pérez "));
        assertEquals("usuario13@example.com", AliasCuentas.resolver("MARIA   lopez"));
    }

    @Test
    public void unCorreoSeDejaTalCual() {
        assertEquals("alguien@correo.com", AliasCuentas.resolver("alguien@correo.com"));
    }

    @Test
    public void unNombreDesconocidoNoCambia() {
        assertEquals("Pedro Ruiz", AliasCuentas.resolver("Pedro Ruiz"));
    }
}
