package com.example.hotelgo.superadmin;

import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.hotelgo.R;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Conecta la fila de chips (id layoutFilterChips) y el buscador (id etSearch) de las
 * listas del Superadmin. Cada chip es un LinearLayout cuyo primer hijo es el TextView.
 */
public final class ChipFilter {

    public interface OnChipSelected {
        void onSelected(int index);
    }

    private ChipFilter() {
    }

    /** Marca el chip {@code initial} y avisa cada vez que se toca otro. */
    public static void bindChips(LinearLayout row, int initial, OnChipSelected listener) {
        for (int i = 0; i < row.getChildCount(); i++) {
            final int index = i;
            row.getChildAt(i).setOnClickListener(v -> {
                select(row, index);
                listener.onSelected(index);
            });
        }
        select(row, initial);
    }

    /** Repinta los chips con {@code selected} activo (-1 = ninguno). */
    public static void bindChipsVisual(LinearLayout row, int selected) {
        select(row, selected);
    }

    private static void select(LinearLayout row, int selected) {
        for (int i = 0; i < row.getChildCount(); i++) {
            View chip = row.getChildAt(i);
            boolean active = i == selected;
            chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_cream);
            TextView label = (TextView) ((ViewGroup) chip).getChildAt(0);
            label.setTextColor(active ? 0xFFFFFFFF : ContextCompat.getColor(chip.getContext(), R.color.hg_gold_dark));
            label.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    /** Llama a {@code onChange} en cada cambio del texto del buscador. */
    public static void bindSearch(EditText search, Runnable onChange) {
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { onChange.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    /** Muestra el mensaje {@code tvEmpty} en lugar de la lista cuando no hay elementos. */
    public static void showEmpty(View list, TextView empty, int count, String message) {
        boolean vacia = count == 0;
        list.setVisibility(vacia ? View.GONE : View.VISIBLE);
        empty.setVisibility(vacia ? View.VISIBLE : View.GONE);
        empty.setText(message);
    }

    /** Texto normalizado para buscar sin importar mayúsculas ni tildes ("huaman" encuentra "Huamán"). */
    public static String normalize(String text) {
        if (text == null) return "";
        String sinTildes = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).trim();
    }

    /** true si alguno de los campos contiene la búsqueda (ya normalizada). */
    public static boolean matches(String query, String... fields) {
        if (query.isEmpty()) return true;
        for (String field : fields) {
            if (normalize(field).contains(query)) return true;
        }
        return false;
    }
}
