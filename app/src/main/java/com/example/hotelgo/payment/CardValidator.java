package com.example.hotelgo.payment;

/**
 * Formato y validación del número y el CVV de una tarjeta (simulada). Las funciones {@code format*} devuelven el
 * texto que debe verse en el campo mientras se escribe; las de validación devuelven el mensaje de error a mostrar
 * o {@code null} si el valor es válido. Son funciones puras (sin Android) para poder probarlas con tests
 * unitarios. El vencimiento (MM/AA) vive en {@code util.CardExpiryFormatter}.
 */
public final class CardValidator {

    /** Dígitos que debe tener el número de tarjeta. */
    public static final int CARD_DIGITS = 16;

    private CardValidator() {
    }

    /** Solo los dígitos de un texto (quita espacios, guiones y la barra). */
    public static String digits(String value) {
        return value == null ? "" : value.replaceAll("\\D", "");
    }

    /** "4111111111111111" → "4111 1111 1111 1111" (máximo 16 dígitos). */
    public static String formatNumber(String raw) {
        String digits = digits(raw);
        if (digits.length() > CARD_DIGITS) digits = digits.substring(0, CARD_DIGITS);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    /** El número debe tener exactamente {@value #CARD_DIGITS} dígitos (los espacios no cuentan). */
    public static String number(String value) {
        String digits = digits(value);
        if (digits.isEmpty()) return "Ingresa el número de tarjeta";
        if (digits.length() != CARD_DIGITS) return "La tarjeta debe tener " + CARD_DIGITS + " dígitos";
        return null;
    }

    public static String cvv(String value) {
        String digits = digits(value);
        if (digits.isEmpty()) return "Ingresa el CVV";
        if (digits.length() < 3 || digits.length() > 4) return "El CVV tiene 3 o 4 dígitos";
        return null;
    }
}
