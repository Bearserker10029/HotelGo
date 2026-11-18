package com.example.hotelgo.payment;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

/**
 * Da formato al número de tarjeta mientras el usuario escribe (ver {@link CardValidator}). El vencimiento usa
 * {@code util.CardExpiryFormatter}.
 */
public final class CardTextWatchers {

    private CardTextWatchers() {
    }

    /** "4111111111111111" se ve "4111 1111 1111 1111". */
    public static void formatNumber(EditText field) {
        field.addTextChangedListener(new NumberFormatter(field));
    }

    private static final class NumberFormatter implements TextWatcher {
        private final EditText field;
        private boolean updating;

        NumberFormatter(EditText field) {
            this.field = field;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            if (updating) return;
            String formatted = CardValidator.formatNumber(s.toString());
            updating = true;
            if (!formatted.contentEquals(s)) s.replace(0, s.length(), formatted);
            field.setError(null); // al corregir, desaparece el error anterior
            updating = false;
        }
    }
}
