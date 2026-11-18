package com.example.hotelgo.auth;

import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Reglas de contraseña de HotelGo: se usan al crear cuenta, al cambiar la clave temporal y al crear un admin. */
public final class PasswordPolicy {

    public static final int MIN = 8;
    public static final int MAX = 64;

    private static final List<String> COMUNES = Arrays.asList(
            "12345678", "123456789", "1234567890", "password", "password1", "contrasena", "contraseña",
            "qwertyui", "qwerty123", "abcd1234", "hotelgo1", "hotelgo123", "admin123", "iloveyou");

    private PasswordPolicy() {
    }

    /**
     * @return el mensaje de lo que falta, o null si la contraseña cumple todo: de 8 a 64 caracteres, sin
     * espacios, con mayúscula, minúscula y número, que no sea una clave común ni contenga la parte del correo
     * antes de la @.
     */
    @Nullable
    public static String validar(@Nullable String clave, @Nullable String correo) {
        if (clave == null || clave.isEmpty()) return "Escribe una contraseña.";
        if (clave.length() < MIN) return "Debe tener al menos " + MIN + " caracteres.";
        if (clave.length() > MAX) return "Debe tener como máximo " + MAX + " caracteres.";
        if (clave.matches(".*\\s.*")) return "No puede tener espacios.";
        if (!clave.matches(".*[A-Z].*")) return "Debe incluir al menos una mayúscula.";
        if (!clave.matches(".*[a-z].*")) return "Debe incluir al menos una minúscula.";
        if (!clave.matches(".*[0-9].*")) return "Debe incluir al menos un número.";
        String minuscula = clave.toLowerCase(Locale.ROOT);
        if (COMUNES.contains(minuscula)) return "Es una contraseña demasiado común. Elige otra.";
        if (correo != null && correo.contains("@")) {
            String usuario = correo.substring(0, correo.indexOf('@')).toLowerCase(Locale.ROOT);
            if (usuario.length() >= 3 && minuscula.contains(usuario)) {
                return "No puede contener tu correo.";
            }
        }
        return null;
    }

    /** Texto corto con los requisitos, para mostrar bajo los campos. */
    public static String requisitos() {
        return "8 a 64 caracteres, con mayúscula, minúscula y número, sin espacios.";
    }
}
