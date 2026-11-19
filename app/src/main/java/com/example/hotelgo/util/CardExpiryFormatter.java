package com.example.hotelgo.util;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import java.time.YearMonth;

/**
 * Vencimiento de tarjeta en formato MM/AA: el usuario escribe solo números y la "/" aparece sola después del
 * mes. Si el primer dígito no puede ser decena de mes (2-9) se completa con 0: "4" → "04/".
 * Al borrar, la "/" no vuelve a aparecer para que se pueda corregir el mes.
 */
public final class CardExpiryFormatter implements TextWatcher {

    private final EditText field;
    private boolean editing;
    private int lengthBefore;

    private CardExpiryFormatter(EditText field) {
        this.field = field;
    }

    /** Conecta el formateador al campo (teclado numérico y máximo "MM/AA"). */
    public static void attach(EditText field) {
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(5)});
        field.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789/"));
        field.addTextChangedListener(new CardExpiryFormatter(field));
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        lengthBefore = s.length();
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {}

    @Override
    public void afterTextChanged(Editable s) {
        if (editing) return;
        boolean deleting = s.length() < lengthBefore;
        String formatted = format(s.toString(), deleting);
        if (formatted.equals(s.toString())) return;
        editing = true;
        s.replace(0, s.length(), formatted);
        field.setSelection(s.length());
        editing = false;
    }

    /** Lo escrito → "MM/AA" (visible para pruebas). */
    public static String format(String raw, boolean deleting) {
        String digits = raw.replaceAll("\\D", "");
        if (digits.length() > 4) digits = digits.substring(0, 4);
        if (digits.isEmpty()) return "";
        if (digits.length() == 1 && digits.charAt(0) > '1') digits = "0" + digits; // "4" → mes 04
        if (digits.length() < 2) return digits;
        // Con 2 dígitos: al escribir se agrega la barra; al borrar se deja el mes solo para poder corregirlo
        if (digits.length() == 2) return deleting ? digits : digits + "/";
        return digits.substring(0, 2) + "/" + digits.substring(2);
    }

    /** null si "MM/AA" es una fecha válida y no vencida; si no, el motivo. */
    public static String validate(String text, YearMonth now) {
        if (text == null || !text.matches("\\d{2}/\\d{2}")) return "Ingresa el vencimiento como MM/AA";
        int month = Integer.parseInt(text.substring(0, 2));
        int year = 2000 + Integer.parseInt(text.substring(3));
        if (month < 1 || month > 12) return "El mes debe estar entre 01 y 12";
        if (YearMonth.of(year, month).isBefore(now)) return "La tarjeta está vencida";
        return null;
    }
}
