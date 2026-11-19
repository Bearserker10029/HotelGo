package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Season;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Precios por temporada: el admin define fechas con recargo (Fiestas Patrias, Inti Raymi...) sobre la tarifa base. */
public class AdminSeasonsFragment extends Fragment {

    private static final Season[] PRESETS = {
            new Season("Fiestas Patrias", "07-26", "07-30", 30),
            new Season("Inti Raymi", "06-20", "06-26", 40),
            new Season("Año Nuevo", "12-26", "01-02", 50),
            new Season("Semana Santa", "04-01", "04-08", 25)};

    private Hotel hotel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.admin_seasons, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        hotel = AdminHotelRepository.getHotel();
        if (hotel == null) {
            Toast.makeText(requireContext(), "Aún no tienes un hotel asignado", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        ((TextView) view.findViewById(R.id.tvSeasonsHotel)).setText(hotel.getName());
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.btnAddSeason).setOnClickListener(v -> showForm(null));
        render();
    }

    private void render() {
        View view = getView();
        if (view == null) return;
        LinearLayout presets = view.findViewById(R.id.llSeasonPresets);
        presets.removeAllViews();
        for (Season preset : PRESETS) {
            TextView row = row(String.format(Locale.US, "%s · %s · +%d%%", preset.getNombre(), preset.rangeLabel(),
                    preset.getRecargoPct()), R.color.hg_gold_dark, true);
            row.setOnClickListener(v -> showForm(preset));
            presets.addView(row);
        }

        LinearLayout list = view.findViewById(R.id.llSeasons);
        list.removeAllViews();
        List<Season> seasons = hotel.getSeasons();
        view.findViewById(R.id.tvSeasonsEmpty).setVisibility(seasons.isEmpty() ? View.VISIBLE : View.GONE);
        for (Season season : seasons) {
            TextView row = row(String.format(Locale.US, "%s\n%s · +%d%% sobre la tarifa base", season.getNombre(),
                    season.rangeLabel(), season.getRecargoPct()), R.color.hg_ink, false);
            row.setOnClickListener(v -> showForm(season));
            row.setOnLongClickListener(v -> {
                confirmDelete(season);
                return true;
            });
            list.addView(row);
        }
        if (!seasons.isEmpty()) {
            TextView hint = new TextView(requireContext());
            hint.setText("Toca una temporada para editarla; mantén presionado para eliminarla.");
            hint.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray));
            hint.setTextSize(12);
            hint.setPadding(0, 6, 0, 0);
            list.addView(hint);
        }
    }

    private TextView row(String text, int colorRes, boolean outline) {
        TextView row = new TextView(requireContext());
        row.setText(text);
        row.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
        row.setTextSize(14);
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(14 * density);
        row.setPadding(pad, pad, pad, pad);
        row.setBackgroundResource(outline ? R.drawable.bg_chip_cream : R.drawable.bg_card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Math.round(8 * density);
        row.setLayoutParams(lp);
        return row;
    }

    /** Formulario para crear (base == null o un preset) o editar (base ya guardada) una temporada. */
    private void showForm(@Nullable Season base) {
        boolean editing = base != null && hotel.getSeasons().contains(base);
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad / 2, pad, 0);
        EditText name = field("Nombre (ej. Fiestas Patrias)", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, base != null ? base.getNombre() : "");
        EditText from = field("Desde (día/mes, ej. 26/07)", InputType.TYPE_CLASS_DATETIME
                | InputType.TYPE_DATETIME_VARIATION_DATE, base != null ? toInput(base.getDesde()) : "");
        EditText to = field("Hasta (día/mes, ej. 30/07)", InputType.TYPE_CLASS_DATETIME
                | InputType.TYPE_DATETIME_VARIATION_DATE, base != null ? toInput(base.getHasta()) : "");
        EditText pct = field("Recargo % (ej. 30)", InputType.TYPE_CLASS_NUMBER,
                base != null ? String.valueOf(base.getRecargoPct()) : "");
        form.addView(name);
        form.addView(from);
        form.addView(to);
        form.addView(pct);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(editing ? "Editar temporada" : "Nueva temporada")
                .setView(form)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            String f = toStored(from.getText().toString().trim());
            String t = toStored(to.getText().toString().trim());
            int percent;
            try {
                percent = Integer.parseInt(pct.getText().toString().trim());
            } catch (NumberFormatException e) {
                percent = -1;
            }
            if (n.length() < 3) { name.setError("Escribe un nombre"); return; }
            if (f == null) { from.setError("Usa día/mes, ej. 26/07"); return; }
            if (t == null) { to.setError("Usa día/mes, ej. 30/07"); return; }
            if (percent < 1 || percent > 300) { pct.setError("Entre 1 y 300"); return; }

            List<Season> seasons = new ArrayList<>(hotel.getSeasons());
            if (editing) seasons.remove(base);
            seasons.add(new Season(n, f, t, percent));
            hotel.setSeasons(seasons);
            HotelRepository.saveSeasons(hotel);
            Toast.makeText(requireContext(), "Temporada guardada", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            render();
        }));
        dialog.show();
    }

    private EditText field(String hint, int inputType, String value) {
        EditText input = new EditText(requireContext());
        input.setHint(hint);
        input.setInputType(inputType);
        input.setSingleLine(true);
        input.setText(value);
        return input;
    }

    private void confirmDelete(Season season) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar temporada")
                .setMessage(season.getNombre() + " dejará de aplicar recargo. Las reservas ya hechas no cambian.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (d, w) -> {
                    List<Season> seasons = new ArrayList<>(hotel.getSeasons());
                    seasons.remove(season);
                    hotel.setSeasons(seasons);
                    HotelRepository.saveSeasons(hotel);
                    render();
                }).show();
    }

    /** "07-26" → "26/07" (lo que escribe el admin). */
    private static String toInput(String stored) {
        if (stored == null || stored.length() != 5) return "";
        return stored.substring(3) + "/" + stored.substring(0, 2);
    }

    /** "26/07" → "07-26"; null si no es un día y mes válidos. */
    @Nullable
    private static String toStored(String input) {
        String[] parts = input.split("/");
        if (parts.length != 2) return null;
        try {
            int day = Integer.parseInt(parts[0].trim());
            int month = Integer.parseInt(parts[1].trim());
            java.time.MonthDay.of(month, day); // lanza si el día no existe en ese mes
            return String.format(Locale.US, "%02d-%02d", month, day);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
