package com.example.hotelgo.auth;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Permite iniciar sesión escribiendo el nombre de perfil (por ejemplo «Juan Pérez») en vez del correo de la
 * cuenta de prueba. Es una ayuda para la demostración: solo conoce las cuentas de prueba del equipo y no
 * consulta ningún servidor, así que no abre datos de otros usuarios. Si el texto ya es un correo, no lo toca.
 */
public final class AliasCuentas {
    private static final Map<String, String> ALIAS = new HashMap<>();

    static {
        // Cliente de prueba
        agregar("usuario12@example.com", "Juan Pérez", "Juan", "Juan Perez", "cliente");
        // Administrador del hotel Máncora Beach House
        agregar("usuario13@example.com", "María López", "Maria", "Maria Lopez", "admin");
        // Taxista de prueba
        agregar("usuario14@example.com", "Carlos García", "Carlos", "Carlos Garcia", "taxista");
    }

    private AliasCuentas() {
    }

    private static void agregar(String correo, String... nombres) {
        for (String n : nombres) ALIAS.put(normalizar(n), correo);
    }

    /** Minúsculas, sin tildes, sin signos y con un solo espacio entre palabras. */
    static String normalizar(String texto) {
        if (texto == null) return "";
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    /** Devuelve el correo de la cuenta si el texto es un alias conocido; si no, el mismo texto. */
    public static String resolver(String entrada) {
        if (entrada == null) return "";
        String texto = entrada.trim();
        if (texto.contains("@")) return texto;
        String correo = ALIAS.get(normalizar(texto));
        return correo != null ? correo : texto;
    }
}
