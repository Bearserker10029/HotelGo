package com.example.hotelgo.client;

import android.content.Context;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.example.hotelgo.data.PaymentRepository;
import com.example.hotelgo.model.PaymentMethod;
import com.example.hotelgo.util.CardExpiryFormatter;

import java.time.YearMonth;

/**
 * Diálogo para agregar una tarjeta (simulada). Se usa en Perfil → Pagos y en Confirmar reserva. Valida número
 * (largo, algoritmo de Luhn y que no esté repetida), vencimiento y CVV. Solo se guarda la marca y los últimos
 * 4 dígitos: nunca el número completo, la fecha ni el CVV.
 */
public final class AddCardDialog {

    public interface OnAdded {
        void onAdded(PaymentMethod method);
    }

    private AddCardDialog() {
    }

    public static void show(Context context, OnAdded onAdded) {
        LinearLayout fields = new LinearLayout(context);
        fields.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(20 * context.getResources().getDisplayMetrics().density);
        fields.setPadding(padding, 0, padding, 0);

        EditText number = field(context, "Número de tarjeta", InputType.TYPE_CLASS_NUMBER);
        number.setFilters(new InputFilter[]{new InputFilter.LengthFilter(23)}); // 19 dígitos + 4 espacios
        number.addTextChangedListener(new GroupDigits(number));
        EditText expiry = field(context, "Vencimiento (MM/AA)", InputType.TYPE_CLASS_NUMBER);
        CardExpiryFormatter.attach(expiry); // la "/" aparece sola al escribir el mes
        EditText cvv = field(context, "CVV", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        cvv.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        fields.addView(number);
        fields.addView(expiry);
        fields.addView(cvv);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Nueva tarjeta")
                .setMessage("Es una simulación. Solo guardaremos la marca y los últimos 4 dígitos.")
                .setView(fields)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null) // se asigna abajo: así no se cierra si hay un error
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String digits = number.getText().toString().replaceAll("\\D", "");
            String problema = validateNumber(digits);
            if (problema != null) {
                number.setError(problema);
                return;
            }
            problema = CardExpiryFormatter.validate(expiry.getText().toString(), YearMonth.now());
            if (problema != null) {
                expiry.setError(problema);
                return;
            }
            problema = validateCvv(cvv.getText().toString(), digits);
            if (problema != null) {
                cvv.setError(problema);
                return;
            }
            PaymentMethod method = PaymentRepository.add(digits);
            if (method == null) {
                number.setError("Revisa el número de tarjeta");
                return;
            }
            Toast.makeText(context, "Tarjeta agregada", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onAdded != null) onAdded.onAdded(method);
        }));
        dialog.show();
    }

    /** null si el número es válido; si no, el motivo. Visible para pruebas. */
    @Nullable
    public static String validateNumber(String digits) {
        if (digits == null || digits.isEmpty()) return "Ingresa el número de tarjeta";
        if (!digits.matches("\\d+")) return "Solo números";
        if (digits.length() < 13 || digits.length() > 19) return "El número debe tener entre 13 y 19 dígitos";
        if (!luhn(digits)) return "Número de tarjeta inválido";
        String last4 = digits.substring(digits.length() - 4);
        for (PaymentMethod saved : PaymentRepository.getMethods()) {
            if (saved.getLastDigits() != null && saved.getLastDigits().endsWith(last4)
                    && saved.getName().equals(PaymentRepository.brandOf(digits))) {
                return "Esa tarjeta ya está guardada";
            }
        }
        return null;
    }

    /** CVV de 3 dígitos (4 en American Express, que empieza con 34 o 37). */
    @Nullable
    public static String validateCvv(String cvv, String digits) {
        int largo = digits != null && digits.matches("3[47].*") ? 4 : 3;
        if (cvv == null || !cvv.matches("\\d{" + largo + "}")) return "El CVV debe tener " + largo + " dígitos";
        return null;
    }

    /** Algoritmo de Luhn: detecta números de tarjeta mal escritos. */
    public static boolean luhn(String digits) {
        int sum = 0;
        boolean doble = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int n = digits.charAt(i) - '0';
            if (doble) {
                n *= 2;
                if (n > 9) n -= 9;
            }
            sum += n;
            doble = !doble;
        }
        return sum % 10 == 0;
    }

    private static EditText field(Context context, String hint, int inputType) {
        EditText field = new EditText(context);
        field.setHint(hint);
        field.setInputType(inputType);
        field.setSingleLine(true);
        return field;
    }

    /** Escribe el número en grupos de 4 ("4111 1111 1111 1111") sin que el usuario ponga los espacios. */
    private static final class GroupDigits implements TextWatcher {
        private final EditText field;
        private boolean editing;

        GroupDigits(EditText field) {
            this.field = field;
        }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }

        @Override
        public void afterTextChanged(Editable s) {
            if (editing) return;
            String digits = s.toString().replaceAll("\\D", "");
            if (digits.length() > 19) digits = digits.substring(0, 19);
            StringBuilder grouped = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (i > 0 && i % 4 == 0) grouped.append(' ');
                grouped.append(digits.charAt(i));
            }
            if (grouped.toString().equals(s.toString())) return;
            editing = true;
            s.replace(0, s.length(), grouped);
            field.setSelection(s.length());
            editing = false;
        }
    }
}
