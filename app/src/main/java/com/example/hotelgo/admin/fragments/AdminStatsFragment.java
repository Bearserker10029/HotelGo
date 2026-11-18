package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.AdminStats;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.ReviewRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Hotel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Estadísticas del hotel: ocupación, ingresos y valoración promedio de los últimos 6 meses, con gráficos. */
public class AdminStatsFragment extends Fragment {

    private static final int MONTHS = 6;

    private final Runnable refresh = this::render;
    private Hotel hotel;
    private AdminStats.Granularidad granularidadIngresos = AdminStats.Granularidad.MES;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.admin_stats, container, false);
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
        ReviewRepository.init(); // idempotente: las reseñas llegan de Firestore
        ((TextView) view.findViewById(R.id.tvStatsHotel)).setText(hotel.getName());
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.chipIncomeDay).setOnClickListener(v -> elegirGranularidad(AdminStats.Granularidad.DIA));
        view.findViewById(R.id.chipIncomeMonth).setOnClickListener(v -> elegirGranularidad(AdminStats.Granularidad.MES));
        view.findViewById(R.id.chipIncomeYear).setOnClickListener(v -> elegirGranularidad(AdminStats.Granularidad.ANIO));
        render();
    }

    @Override
    public void onStart() {
        super.onStart();
        BookingRepository.addListener(refresh);
        ReviewRepository.addListener(refresh);
        RoomRepository.addListener(refresh);
    }

    @Override
    public void onStop() {
        BookingRepository.removeListener(refresh);
        ReviewRepository.removeListener(refresh);
        RoomRepository.removeListener(refresh);
        super.onStop();
    }

    private void render() {
        View view = getView();
        if (view == null || !isAdded() || hotel == null) return;
        int rooms = RoomRepository.getAdminRooms().size();
        List<AdminStats.Month> data = AdminStats.compute(BookingRepository.getAll(), rooms,
                ReviewRepository.getReviews(hotel.getId()), YearMonth.now(), MONTHS);

        List<String> labels = new ArrayList<>();
        for (AdminStats.Month m : data) {
            labels.add(m.month.getMonth().getDisplayName(TextStyle.SHORT, new Locale("es", "PE")));
        }

        AdminStats.Month current = data.get(data.size() - 1);
        ((TextView) view.findViewById(R.id.tvStatsSummary)).setText(String.format(Locale.US,
                "Este mes\nOcupación %.0f%% • Ingresos S/ %,.2f\nReservas %d • Valoración %s", current.occupancyPct,
                current.income, current.bookings, current.ratingCount == 0 ? "sin reseñas"
                        : String.format(Locale.US, "%.1f ★ (%d)", current.avgRating, current.ratingCount)));
        ((TextView) view.findViewById(R.id.tvStatsRatingNote)).setText(rooms == 0
                ? "Registra habitaciones para calcular la ocupación."
                : "Los meses sin reseñas aparecen en 0. Ocupación sobre " + rooms + " habitaciones.");

        int gold = ContextCompat.getColor(requireContext(), R.color.hg_gold);
        int green = ContextCompat.getColor(requireContext(), R.color.hg_green);
        int ink = ContextCompat.getColor(requireContext(), R.color.hg_ink);
        int gray = ContextCompat.getColor(requireContext(), R.color.hg_gray_nav);

        // Ocupación
        List<BarEntry> occupancy = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) occupancy.add(new BarEntry(i, (float) data.get(i).occupancyPct));
        BarChart bar = view.findViewById(R.id.chartStatsOccupancy);
        BarDataSet barSet = new BarDataSet(occupancy, "Ocupación");
        barSet.setColor(gold);
        barSet.setValueTextColor(ink);
        barSet.setValueTextSize(10f);
        BarData barData = new BarData(barSet);
        barData.setBarWidth(0.6f);
        styleAxis(bar.getXAxis(), labels, gray);
        bar.getAxisLeft().setAxisMinimum(0f);
        bar.getAxisLeft().setAxisMaximum(100f);
        bar.getAxisLeft().setTextColor(gray);
        bar.getAxisRight().setEnabled(false);
        bar.getDescription().setEnabled(false);
        bar.getLegend().setEnabled(false);
        bar.setData(barData);
        bar.invalidate();

        renderIncome(view, green, gray, ink);

        // Valoración (0 a 5)
        List<Entry> rating = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) rating.add(new Entry(i, (float) data.get(i).avgRating));
        drawLine(view.findViewById(R.id.chartStatsRating), rating, "Valoración",
                ContextCompat.getColor(requireContext(), R.color.hg_orange), labels, gray, ink, 0f, 5f);
    }

    private void elegirGranularidad(AdminStats.Granularidad granularidad) {
        granularidadIngresos = granularidad;
        pintarChipsIngresos();
        render();
    }

    private void pintarChipsIngresos() {
        View view = getView();
        if (view == null) return;
        pintarChip(view.findViewById(R.id.chipIncomeDay), granularidadIngresos == AdminStats.Granularidad.DIA);
        pintarChip(view.findViewById(R.id.chipIncomeMonth), granularidadIngresos == AdminStats.Granularidad.MES);
        pintarChip(view.findViewById(R.id.chipIncomeYear), granularidadIngresos == AdminStats.Granularidad.ANIO);
    }

    private void pintarChip(View chip, boolean activo) {
        chip.setBackgroundResource(activo ? R.drawable.bg_chip_active : R.drawable.bg_chip_inactive);
        ((TextView) chip).setTypeface(null, activo ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    /** Ingresos diarios (últimos 14 días), mensuales (6 meses) o anuales (5 años), según el chip elegido. */
    private void renderIncome(View view, int color, int axisColor, int textColor) {
        pintarChipsIngresos();
        int cantidad;
        String titulo;
        switch (granularidadIngresos) {
            case DIA:
                cantidad = 14;
                titulo = "Ingresos por día (S/, últimos 14 días)";
                break;
            case ANIO:
                cantidad = 5;
                titulo = "Ingresos por año (S/)";
                break;
            default:
                cantidad = MONTHS;
                titulo = "Ingresos por mes (S/)";
        }
        ((TextView) view.findViewById(R.id.tvIncomeTitle)).setText(titulo);
        List<AdminStats.Periodo> periodos = AdminStats.computeIngresos(BookingRepository.getAll(),
                granularidadIngresos, java.time.LocalDate.now(), cantidad);

        List<String> labels = new ArrayList<>();
        List<Entry> income = new ArrayList<>();
        for (int i = 0; i < periodos.size(); i++) {
            labels.add(periodos.get(i).label);
            income.add(new Entry(i, (float) periodos.get(i).income));
        }
        drawLine(view.findViewById(R.id.chartStatsIncome), income, "Ingresos", color, labels, axisColor, textColor,
                0f, null);
    }

    private void drawLine(LineChart chart, List<Entry> entries, String label, int color, List<String> labels,
                          int axisColor, int textColor, float min, @Nullable Float max) {
        LineDataSet set = new LineDataSet(entries, label);
        set.setColor(color);
        set.setLineWidth(2.5f);
        set.setCircleColor(color);
        set.setCircleRadius(4f);
        set.setDrawValues(true);
        set.setValueTextColor(textColor);
        set.setValueTextSize(10f);
        styleAxis(chart.getXAxis(), labels, axisColor);
        chart.getAxisLeft().setAxisMinimum(min);
        if (max != null) chart.getAxisLeft().setAxisMaximum(max);
        chart.getAxisLeft().setTextColor(axisColor);
        chart.getAxisRight().setEnabled(false);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setData(new LineData(set));
        chart.invalidate();
    }

    private void styleAxis(XAxis axis, List<String> labels, int color) {
        axis.setValueFormatter(new IndexAxisValueFormatter(labels));
        axis.setPosition(XAxis.XAxisPosition.BOTTOM);
        axis.setGranularity(1f);
        axis.setDrawGridLines(false);
        axis.setTextColor(color);
    }
}
