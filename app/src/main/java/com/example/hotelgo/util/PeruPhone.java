package com.example.hotelgo.util;

import androidx.annotation.Nullable;

/**
 * Teléfonos del Perú. Acepta:
 * - Celular: 9 dígitos que empiezan con 9 (984 123 456).
 * - Fijo de Lima: 01 + 7 dígitos (01 234 5678).
 * - Fijo de provincia: 0 + código de ciudad de 2 dígitos (41 a 84) + 6 dígitos (084 123456).
 * Con o sin el 0 inicial en los fijos, y con prefijo +51 o 0051. Se pueden escribir espacios, guiones y paréntesis.
 * Rechaza números repetidos (333333333) o en secuencia (123456789).
 */
public final class PeruPhone {

    public static final String FORMATOS = "Ingresa un teléfono del Perú: celular de 9 dígitos que empiece con 9 "
            + "(ej. 984 123 456) o fijo con código de ciudad (ej. 084 123456, 01 234 7821).";

    private PeruPhone() {
    }

    /** Solo dígitos (y el + inicial si lo había): "(084) 123-456" → "084123456". */
    public static String limpiar(@Nullable String texto) {
        return texto == null ? "" : texto.replaceAll("[\\s\\-().]", "");
    }

    /** Número nacional sin prefijo de país: "+51984123456" → "984123456". Vacío si no se pudo leer. */
    public static String normalizar(@Nullable String texto) {
        String limpio = limpiar(texto);
        if (limpio.startsWith("+51")) limpio = limpio.substring(3);
        else if (limpio.startsWith("0051")) limpio = limpio.substring(4);
        return limpio;
    }

    /** null si es un teléfono válido (o está vacío: es opcional); si no, el motivo. */
    @Nullable
    public static String validar(@Nullable String texto) {
        String limpio = limpiar(texto);
        if (limpio.isEmpty()) return null;
        if (!limpio.matches("\\+?\\d+")) return "El teléfono solo puede tener números (y un + al inicio)";
        String nacional = normalizar(texto);
        if (!nacional.matches("\\d+")) return "El teléfono solo puede tener números (y un + al inicio)";
        if (!esFormatoPeruano(nacional)) return FORMATOS;
        if (pareceFalso(nacional)) return "Ese número no parece real. Escribe el teléfono del hotel.";
        return null;
    }

    private static boolean esFormatoPeruano(String n) {
        if (n.matches("9\\d{8}")) return true;               // celular
        if (n.matches("0?1\\d{7}")) return true;              // Lima
        return n.matches("0?[4-8]\\d\\d{6}");                 // provincias (41 a 84 + 6 dígitos)
    }

    /** Todos los dígitos iguales, 7 o más repetidos seguidos, o una secuencia ascendente/descendente larga. */
    static boolean pareceFalso(String n) {
        String digitos = n.startsWith("0") ? n.substring(1) : n;
        if (digitos.matches("(\\d)\\1+")) return true;
        if (digitos.matches(".*(\\d)\\1{6,}.*")) return true;
        return secuencia(digitos, 1) || secuencia(digitos, -1);
    }

    private static boolean secuencia(String digitos, int paso) {
        int seguidos = 1;
        for (int i = 1; i < digitos.length(); i++) {
            int actual = digitos.charAt(i) - '0';
            int anterior = digitos.charAt(i - 1) - '0';
            seguidos = actual == Math.floorMod(anterior + paso, 10) ? seguidos + 1 : 1;
            if (seguidos >= 7) return true;
        }
        return false;
    }
}
