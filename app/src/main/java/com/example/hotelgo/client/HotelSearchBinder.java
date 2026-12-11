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
import androidx.fragment.app.FragmentActivity;

import com.example.hotelgo.R;
import com.example.hotelgo.data.AvailabilityRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.HotelServiceRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Hotel;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Buscador y filtros (Fechas, Estrellas y Ciudad) compartidos por Inicio y Buscar. Los layouts client_search_bar
 * y client_filter_chips se incluyen en cada pantalla; cualquier cambio vuelve a calcular la lista con
 * {@link HotelRepository#getSearchResults()} y se la entrega al listener.
 * Las fechas se eligen al inicio: con ellas solo quedan los hoteles que tienen alguna habitación libre esas
 * noches para los huéspedes indicados (consulta la ocupación real en Firestore).
 */
public final class HotelSearchBinder {

    public interface Listener {
        /** @param activo true si hay texto o algún filtro aplicado; @param ciudad ciudad elegida o null. */
        void onResultados(@NonNull List<Hotel> resultados, boolean activo, String ciudad);
    }

    private static final float[] MIN_RATINGS = {0f, 4.0f, 4.5f, 4.8f};

    private final View root;
    private final Listener listener;
    private float minRating = 0f;
    /** true mientras el texto se escribe desde el código, para no devolverlo a SearchCriteria. */
    private boolean syncingText;
    private static final String[] SORT_LABELS = {"Ordenar", "Precio ↑", "Precio ↓", "Mejor valorados"};
    /** Servicios que el hotel debe ofrecer (todos los marcados). Cada opción busca una palabra en sus servicios. */
    private static final String[] SERVICE_LABELS = {"Piscina", "Desayuno", "Wifi", "Spa", "Estacionamiento",
            "Lavandería", "Traslado", "Admite mascotas", "Admite niños", "Accesible"};
    private static final String[] SERVICE_KEYWORDS = {"piscina", "desayuno", "wifi", "spa", "estacion",
            "lavander", "transfer", null, null, null};
    private final boolean[] serviceChecked = new boolean[SERVICE_LABELS.length];
    /** Reacciona a fechas, huéspedes, ocupación y habitaciones nuevas mientras la pantalla está visible. */
    private final Runnable onDataChanged = this::refreshFromData;

    private HotelSearchBinder(View root, Listener listener) {
        this.root = root;
        this.listener = listener;
    }

    public static void bind(@NonNull View root, @NonNull Listener listener) {
        new HotelSearchBinder(root, listener).init();
    }

    private void init() {
        EditText etSearch = root.findViewById(R.id.etHotelSearch);
        // El texto vive en SearchCriteria: si Android restaurara el antiguo, pisaría lo que aplicó el asistente
        etSearch.setSaveEnabled(false);
        syncText();
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (syncingText) return;
                SearchCriteria.setLocation(s == null ? "" : s.toString());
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

        root.findViewById(R.id.chipDates).setOnClickListener(v -> elegirFechas());
        root.findViewById(R.id.chipDates).setOnLongClickListener(v -> {
            if (!SearchCriteria.hasDates()) return false;
            SearchCriteria.clearDates(); // mantener presionado: quitar las fechas y ver todos los hoteles
            return true;
        });
        root.findViewById(R.id.chipRating).setOnClickListener(this::elegirEstrellas);
        root.findViewById(R.id.chipCity).setOnClickListener(this::elegirCiudad);
        root.findViewById(R.id.chipSort).setOnClickListener(this::elegirOrden);
        root.findViewById(R.id.chipServices).setOnClickListener(v -> elegirServicios());
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(@NonNull View v) { escuchar(); }
            @Override public void onViewDetachedFromWindow(@NonNull View v) { dejarDeEscuchar(); }
        });
        if (root.isAttachedToWindow()) escuchar();
        pintarChips();
        aplicar();
    }

    private void escuchar() {
        SearchCriteria.addListener(onDataChanged);
        AvailabilityRepository.addListener(onDataChanged);
        RoomRepository.addListener(onDataChanged);
        HotelRepository.addListener(onDataChanged);
        HotelServiceRepository.addListener(onDataChanged);
        refreshFromData();
    }

    private void dejarDeEscuchar() {
        SearchCriteria.removeListener(onDataChanged);
        AvailabilityRepository.removeListener(onDataChanged);
        RoomRepository.removeListener(onDataChanged);
        HotelRepository.removeListener(onDataChanged);
        HotelServiceRepository.removeListener(onDataChanged);
    }

    private void elegirOrden(View anchor) {
        PopupMenu menu = new PopupMenu(anchor.getContext(), anchor);
        menu.getMenu().add(0, 0, 0, "Sin orden");
        menu.getMenu().add(0, 1, 1, "Precio: menor a mayor");
        menu.getMenu().add(0, 2, 2, "Precio: mayor a menor");
        menu.getMenu().add(0, 3, 3, "Mejor valorados");
        menu.setOnMenuItemClickListener(item -> {
            SearchCriteria.setSort(item.getItemId());
            pintarChips();
            aplicar();
            return true;
        });
        menu.show();
    }

    private void elegirServicios() {
        boolean[] draft = serviceChecked.clone();
        new androidx.appcompat.app.AlertDialog.Builder(root.getContext())
                .setTitle("Servicios del hotel")
                .setMultiChoiceItems(SERVICE_LABELS, draft, (dialog, which, checked) -> draft[which] = checked)
                .setNeutralButton("Limpiar", (dialog, which) -> {
                    java.util.Arrays.fill(serviceChecked, false);
                    pintarChips();
                    aplicar();
                })
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Aplicar", (dialog, which) -> {
                    System.arraycopy(draft, 0, serviceChecked, 0, draft.length);
                    pintarChips();
                    aplicar();
                })
                .show();
    }

    private int serviciosActivos() {
        int count = 0;
        for (boolean checked : serviceChecked) if (checked) count++;
        return count;
    }

    /** ¿El hotel ofrece todos los servicios marcados? Los del texto se buscan en los servicios que registró el admin. */
    private boolean cumpleServicios(Hotel h) {
        if (serviciosActivos() == 0) return true;
        List<com.example.hotelgo.model.HotelService> services = HotelServiceRepository.getForHotel(h.getId());
        for (int i = 0; i < serviceChecked.length; i++) {
            if (!serviceChecked[i]) continue;
            if (SERVICE_KEYWORDS[i] != null) {
                boolean found = false;
                for (com.example.hotelgo.model.HotelService s : services) {
                    if (HotelSearch.normalize(s.getName()).contains(SERVICE_KEYWORDS[i])) {
                        found = true;
                        break;
                    }
                }
                if (!found) return false;
            } else if (i == 7 && !h.isPetsAllowed()) {
                return false;
            } else if (i == 8 && !h.isChildrenAllowed()) {
                return false;
            } else if (i == 9 && !h.isAccessible()) {
                return false;
            }
        }
        return true;
    }

    private void syncText() {
        EditText etSearch = root.findViewById(R.id.etHotelSearch);
        String location = SearchCriteria.getLocation();
        if (etSearch.getText().toString().equals(location)) return;
        syncingText = true;
        etSearch.setText(location);
        etSearch.setSelection(location.length());
        syncingText = false;
    }

    private void refreshFromData() {
        root.post(() -> {
            if (SearchCriteria.hasDates()) {
                AvailabilityRepository.request(SearchCriteria.getCheckIn(), SearchCriteria.getCheckOut());
            }
            syncText();
            pintarChips();
            aplicar();
        });
    }

    private void elegirFechas() {
        Context context = root.getContext();
        if (context instanceof FragmentActivity) {
            StayDatesPicker.show(((FragmentActivity) context).getSupportFragmentManager(), null);
        }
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
            SearchCriteria.setCity(item.getItemId() == 0 ? null : lista.get(item.getItemId() - 1));
            pintarChips();
            aplicar();
            return true;
        });
        menu.show();
    }

    private void pintarChips() {
        boolean conFechas = SearchCriteria.hasDates();
        pintar(R.id.chipDates, R.id.tvChipDates, conFechas, conFechas ? SearchCriteria.datesLabel() : "Fechas");
        ((android.widget.ImageView) root.findViewById(R.id.imgChipDates)).setColorFilter(ContextCompat.getColor(
                root.getContext(), conFechas ? R.color.hg_orange : R.color.hg_gold_dark));
        pintar(R.id.chipRating, R.id.tvChipRating, minRating > 0f,
                minRating > 0f ? String.format(Locale.US, "★ %.1f+", minRating) : "Estrellas");
        String city = SearchCriteria.getCity();
        int sort = SearchCriteria.getSort();
        pintar(R.id.chipCity, R.id.tvChipCity, city != null, city != null ? city : "Ciudad");
        pintar(R.id.chipSort, R.id.tvChipSort, sort != SearchCriteria.SORT_NONE, SORT_LABELS[sort]);
        int servicios = serviciosActivos();
        pintar(R.id.chipServices, R.id.tvChipServices, servicios > 0,
                servicios > 0 ? "Servicios (" + servicios + ")" : "Servicios");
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
        HotelSearch.Query query = HotelSearch.current();
        query.minRating = minRating;
        List<Hotel> resultados = HotelSearch.filter(HotelRepository.getSearchResults(), query);
        resultados.removeIf(h -> !cumpleServicios(h));
        boolean activo = !query.location.trim().isEmpty() || minRating > 0f || query.city != null
                || SearchCriteria.hasDates() || query.sort != SearchCriteria.SORT_NONE || serviciosActivos() > 0;
        listener.onResultados(resultados, activo, query.city);
    }
}
