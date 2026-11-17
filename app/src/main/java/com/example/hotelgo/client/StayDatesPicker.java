package com.example.hotelgo.client;

import androidx.annotation.NonNull;
import androidx.core.util.Pair;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Selector del rango de fechas de la estadía, el mismo en Inicio, Buscar y la selección de habitación. Lo
 * elegido queda en {@link SearchCriteria}: así las fechas se eligen al inicio y acompañan todo el flujo.
 */
public final class StayDatesPicker {

    private StayDatesPicker() {}

    /** Abre el selector; al aceptar guarda las fechas (mínimo 1 noche) y ejecuta onPicked. */
    public static void show(@NonNull FragmentManager fm, Runnable onPicked) {
        MaterialDatePicker.Builder<Pair<Long, Long>> builder = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("¿Cuándo te hospedas?")
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setValidator(DateValidatorPointForward.from(toUtc(LocalDate.now()))).build());
        if (SearchCriteria.hasDates()) {
            builder.setSelection(new Pair<>(toUtc(SearchCriteria.getCheckIn()), toUtc(SearchCriteria.getCheckOut())));
        }
        MaterialDatePicker<Pair<Long, Long>> picker = builder.build();
        picker.addOnPositiveButtonClickListener(selection -> {
            LocalDate from = fromUtc(selection.first);
            LocalDate to = fromUtc(selection.second);
            if (!to.isAfter(from)) to = from.plusDays(1); // mínimo 1 noche
            SearchCriteria.setDates(from, to);
            if (onPicked != null) onPicked.run();
        });
        picker.show(fm, "stayDates");
    }

    // MaterialDatePicker trabaja en milisegundos UTC
    private static long toUtc(LocalDate date) { return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(); }
    private static LocalDate fromUtc(long millis) { return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(); }
}
