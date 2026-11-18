package com.example.hotelgo.payment;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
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
 * Diálogo para agregar una tarjeta (simulada). Se usa en Perfil → Métodos de pago y también al reservar, para
 * poder agregarla ahí mismo. No se cierra mientras haya un dato inválido.
 */
public final class AddCardDialog {

    private AddCardDialog() {
    }

    /**
     * @param context contexto de una Activity (el diálogo lo necesita)
     * @param onSaved se ejecuta cuando la tarjeta ya quedó guardada (para refrescar la pantalla); puede ser null
     */
    public static void show(Context context, @Nullable Runnable onSaved) {
        int padding = Math.round(20 * context.getResources().getDisplayMetrics().density);

        EditText number = field(context, "Número de tarjeta (16 dígitos)", 19, false);
        CardTextWatchers.formatNumber(number);
        EditText expiry = field(context, "Vencimiento (MM/AA)", 5, false);
        CardExpiryFormatter.attach(expiry); // la "/" aparece sola (formateador compartido, con su propio test)
        EditText cvv = field(context, "CVV", 4, true);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams expiryParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f);
        LinearLayout.LayoutParams cvvParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cvvParams.setMarginStart(padding / 2);
        row.addView(expiry, expiryParams);
        row.addView(cvv, cvvParams);

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(padding, 0, padding, 0);
        form.addView(number);
        form.addView(row);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Nueva tarjeta")
                .setMessage("Es una simulación. Solo guardaremos la marca y los últimos 4 dígitos.")
                .setView(form)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null) // el clic se define abajo para no cerrar el diálogo si hay errores
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String numberError = CardValidator.number(number.getText().toString());
            String expiryError = CardExpiryFormatter.validate(expiry.getText().toString(), YearMonth.now());
            String cvvError = CardValidator.cvv(cvv.getText().toString());
            number.setError(numberError);
            expiry.setError(expiryError);
            cvv.setError(cvvError);
            if (numberError != null) {
                number.requestFocus();
            } else if (expiryError != null) {
                expiry.requestFocus();
            } else if (cvvError != null) {
                cvv.requestFocus();
            }
            if (numberError != null || expiryError != null || cvvError != null) return;

            PaymentMethod saved = PaymentRepository.add(CardValidator.digits(number.getText().toString()));
            if (saved == null) {
                Toast.makeText(context, "No se pudo guardar la tarjeta", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            Toast.makeText(context, "Tarjeta agregada: " + saved.getName() + " " + saved.getLastDigits(),
                    Toast.LENGTH_SHORT).show();
            if (onSaved != null) onSaved.run();
        }));
        dialog.show();
    }

    private static EditText field(Context context, String hint, int maxLength, boolean secret) {
        EditText field = new EditText(context);
        field.setHint(hint);
        field.setInputType(secret
                ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD
                : InputType.TYPE_CLASS_NUMBER);
        field.setSingleLine(true);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        return field;
    }
}
