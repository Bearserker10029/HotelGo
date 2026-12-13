package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;

import com.example.hotelgo.R;
import com.example.hotelgo.client.SearchCriteria;
import com.example.hotelgo.client.StayDatesPicker;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public class SearchPreferencesFragment extends Fragment {
    /** Mantiene los controles al día cuando los criterios cambian desde otra pantalla (p. ej. el asistente IA). */
    private final Runnable syncControls = this::syncFromCriteria;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_search_preferences, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        TextView dates = view.findViewById(R.id.btnStayDates);
        dates.setText(SearchCriteria.datesLabel());
        dates.setOnClickListener(v -> showDatePicker(dates));
        setupSeek(view, R.id.seekAdults, R.id.tvAdults, SearchCriteria.getAdults() - 1, "Adultos");
        setupSeek(view, R.id.seekChildren, R.id.tvChildren, SearchCriteria.getChildren(), "Niños");
        setupSeek(view, R.id.seekPets, R.id.tvPets, SearchCriteria.getPets(), "Mascotas");
        setupSeek(view, R.id.seekDisabled, R.id.tvDisabled, SearchCriteria.getDisabled(), "Personas con discapacidad");
        SearchCriteria.addListener(syncControls);
        view.findViewById(R.id.btnApplyCriteria).setOnClickListener(v -> {
            apply(view);
            if (getParentFragment() instanceof SearchFragment) ((SearchFragment) getParentFragment()).showResults();
        });
    }

    private void setupSeek(View root, int seekId, int labelId, int progress, String name) {
        SeekBar seek = root.findViewById(seekId);
        TextView label = root.findViewById(labelId);
        seek.setProgress(progress);
        Runnable update = () -> {
            int value = seek.getProgress() + (seekId == R.id.seekAdults ? 1 : 0);
            label.setText(name + ": " + value);
        };
        update.run();
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                update.run();
                // Un cambio hecho desde el código no debe volver a escribir los criterios a medio actualizar
                if (fromUser) apply(root);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
    }

    private void syncFromCriteria() {
        View view = getView();
        if (view == null) return;
        ((SeekBar) view.findViewById(R.id.seekAdults)).setProgress(SearchCriteria.getAdults() - 1);
        ((SeekBar) view.findViewById(R.id.seekChildren)).setProgress(SearchCriteria.getChildren());
        ((SeekBar) view.findViewById(R.id.seekPets)).setProgress(SearchCriteria.getPets());
        ((SeekBar) view.findViewById(R.id.seekDisabled)).setProgress(SearchCriteria.getDisabled());
        ((TextView) view.findViewById(R.id.btnStayDates)).setText(SearchCriteria.datesLabel());
    }

    @Override public void onDestroyView() {
        SearchCriteria.removeListener(syncControls);
        super.onDestroyView();
    }

    private void apply(View root) {
        SearchCriteria.setGuests(((SeekBar) root.findViewById(R.id.seekAdults)).getProgress() + 1,
                ((SeekBar) root.findViewById(R.id.seekChildren)).getProgress(),
                ((SeekBar) root.findViewById(R.id.seekPets)).getProgress());
        SearchCriteria.setDisabled(((SeekBar) root.findViewById(R.id.seekDisabled)).getProgress());
    }

    private void showDatePicker(TextView label) {
        StayDatesPicker.show(getParentFragmentManager(), () -> label.setText(SearchCriteria.datesLabel()));
    }

    private static long toUtc(LocalDate date) { return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(); }
    private static LocalDate fromUtc(long millis) { return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(); }
}
