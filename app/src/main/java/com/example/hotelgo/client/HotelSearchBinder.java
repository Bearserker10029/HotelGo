package com.example.hotelgo.client;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.hotelgo.R;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.model.Hotel;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Buscador y filtros (Estrellas y Ciudad) compartidos por Inicio y Buscar. Los layouts client_search_bar y
 * client_filter_chips se incluyen en cada pantalla; cualquier cambio vuelve a calcular la lista con
 * {@link HotelRepository#getSearchResults()} y se la entrega al listener.
 */
public final class HotelSearchBinder {

    public interface Listener {
        /** @param activo true si hay texto o algún filtro aplicado; @param ciudad ciudad elegida o null. */
        void onResultados(@NonNull List<Hotel> resultados, boolean activo, String ciudad);
    }

    private static final float[] MIN_RATINGS = {0f, 4.0f, 4.5f, 4.8f};

    private final View root;
    private final Listener listener;
    private String query = "";
    private float minRating = 0f;
    private String city = null;

    private HotelSearchBinder(View root, Listener listener) {
        this.root = root;
        this.listener = listener;
    }

    public static void bind(@NonNull View root, @NonNull Listener listener) {
        new HotelSearchBinder(root, listener).init();
    }

    private void init() {
        EditText etSearch = root.findViewById(R.id.etHotelSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s == null ? "" : s.toString();
                aplicar();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                InputMethodManager imm = (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                v.clearFocus();
                return true;
            }
            return false;
        });

        root.findViewById(R.id.chipRating).setOnClickListener(this::elegirEstrellas);
        root.findViewById(R.id.chipCity).setOnClickListener(this::elegirCiudad);
        pintarChips();
        aplicar();
    }

    private void elegirEstrellas(View anchor) {
        PopupMenu menu = new PopupMenu(anchor.getContext(), anchor);
        menu.getMenu().add(0, 0, 0, "Todas");
        menu.getMenu().add(0, 1, 1, "4.0 o más");
        menu.getMenu().add(0, 2, 2, "4.5 o más");
        menu.getMenu().add(0, 3, 3, "4.8 o más");
        menu.setOnMenuItemClickListener(item -> {
            minRating = MIN_RATINGS[item.getItemId()];
            pintarChips();
            aplicar();
            return true;
        });
        menu.show();
    }

    private void elegirCiudad(View anchor) {
        Set<String> ciudades = new LinkedHashSet<>();
        for (Hotel h : HotelRepository.getSearchResults()) ciudades.add(h.getCity());
        List<String> lista = new ArrayList<>(ciudades);

        PopupMenu menu = new PopupMenu(anchor.getContext(), anchor);
        menu.getMenu().add(0, 0, 0, "Todas");
        for (int i = 0; i < lista.size(); i++) menu.getMenu().add(0, i + 1, i + 1, lista.get(i));
        menu.setOnMenuItemClickListener(item -> {
            city = item.getItemId() == 0 ? null : lista.get(item.getItemId() - 1);
            pintarChips();
            aplicar();
            return true;
        });
        menu.show();
    }

    private void pintarChips() {
        pintar(R.id.chipRating, R.id.tvChipRating, minRating > 0f,
                minRating > 0f ? String.format(Locale.US, "★ %.1f+", minRating) : "Estrellas");
        pintar(R.id.chipCity, R.id.tvChipCity, city != null, city != null ? city : "Ciudad");
    }

    private void pintar(int chipId, int labelId, boolean activo, String texto) {
        View chip = root.findViewById(chipId);
        TextView label = root.findViewById(labelId);
        label.setText(texto);
        label.setTextColor(ContextCompat.getColor(root.getContext(), activo ? R.color.hg_orange : R.color.hg_gold_dark));
        label.setTypeface(null, activo ? Typeface.BOLD : Typeface.NORMAL);
        chip.setBackgroundResource(activo ? R.drawable.bg_chip_outline_gold : R.drawable.bg_chip_cream);
    }

    private void aplicar() {
        String q = normalizar(query.trim());
        List<Hotel> resultados = new ArrayList<>();
        for (Hotel h : HotelRepository.getSearchResults()) {
            if (h.getRating() < minRating) continue;
            if (city != null && !city.equals(h.getCity())) continue;
            if (!q.isEmpty() && !(normalizar(h.getName()).contains(q)
                    || normalizar(h.getCity()).contains(q)
                    || normalizar(h.getAddress()).contains(q))) continue;
            resultados.add(h);
        }
        boolean activo = !q.isEmpty() || minRating > 0f || city != null;
        listener.onResultados(resultados, activo, city);
    }

    /** Minúsculas y sin tildes: "cusco" encuentra "Cusco" y "peru" encuentra "Perú". */
    private static String normalizar(String s) {
        String n = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
