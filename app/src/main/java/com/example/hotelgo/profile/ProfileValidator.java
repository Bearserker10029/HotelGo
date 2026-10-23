package com.example.hotelgo.profile;

import java.util.regex.Pattern;

/**
 * Validación de los campos del perfil. Cada método devuelve el mensaje de error a mostrar o {@code null}
 * si el valor es válido. Son funciones puras (sin Android) para poder probarlas con tests unitarios.
 */
public final class ProfileValidator {

    private static final Pattern NAME = Pattern.compile("^\\p{L}[\\p{L} .'-]*$");
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_SEPARATORS = Pattern.compile("[\\s\\-()+]");
    private static final Pattern DIGITS = Pattern.compile("^\\d+$");

    private static final int MIN_NAME = 2;
    private static final int MIN_PHONE_DIGITS = 7;
    private static final int MAX_PHONE_DIGITS = 15;
    private static final int MIN_ADDRESS = 5;

    private ProfileValidator() {
    }

    /** @param what lo que se pide, para el mensaje (p. ej. "tus nombres"). */
    public static String name(String value, String what) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) return "Ingresa " + what;
        if (v.length() < MIN_NAME) return "Mínimo " + MIN_NAME + " letras";
        if (!NAME.matcher(v).matches()) return "Solo letras y espacios";
        return null;
    }

    public static String email(String value) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) return "Ingresa tu correo electrónico";
        if (!EMAIL.matcher(v).matches()) return "Correo no válido";
        return null;
    }

    public static String phone(String value) {
        String v = value == null ? "" : PHONE_SEPARATORS.matcher(value.trim()).replaceAll("");
        if (v.isEmpty()) return "Ingresa tu teléfono";
        if (!DIGITS.matcher(v).matches()) return "Solo números";
        if (v.length() < MIN_PHONE_DIGITS || v.length() > MAX_PHONE_DIGITS) {
            return "Debe tener entre " + MIN_PHONE_DIGITS + " y " + MAX_PHONE_DIGITS + " dígitos";
        }
        return null;
    }

    public static String address(String value) {
        String v = value == null ? "" : value.trim();
        if (v.length() < MIN_ADDRESS) return "Ingresa tu domicilio (mínimo " + MIN_ADDRESS + " caracteres)";
        return null;
    }
}
