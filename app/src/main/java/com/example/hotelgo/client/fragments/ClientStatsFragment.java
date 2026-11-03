package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.ClientStatsRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.model.Reservation;
import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Mis estadísticas: gasto por mes (LineChart) y noches por hotel (HorizontalBarChart) con las reservas reales. */
public class ClientStatsFragment extends Fragment {

    private static final int MONTHS_SHOWN = 12;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        // Como pestaña del perfil el título lo da la pestaña y "Atrás" lo maneja el host
        if (getParentFragment() instanceof ProfileHostFragment) {
            view.findViewById(R.id.clientTopBar).setVisibility(View.GONE);
        }

        List<Reservation> reservations = ReservationRepository.getAll();
        ClientStatsRepository.Summary summary = ClientStatsRepository.summary(reservations);

        ((TextView) view.findViewById(R.id.tvStatStays)).setText(String.valueOf(summary.completedStays));
        ((TextView) view.findViewById(R.id.tvStatNights)).setText(String.valueOf(summary.nights));
        ((TextView) view.findViewById(R.id.tvStatSpent))
                .setText(String.format(Locale.US, "S/ %,.0f", summary.totalSpent));

        boolean hasData = summary.completedStays > 0;
        view.findViewById(R.id.tvStatsEmpty).setVisibility(hasData ? View.GONE : View.VISIBLE);
        view.findViewById(R.id.layoutCharts).setVisibility(hasData ? View.VISIBLE : View.GONE);
        if (!hasData) return;

        bindSpendingChart(view.findViewById(R.id.chartSpending),
                ClientStatsRepository.spendingByMonth(reservations, YearMonth.now(), MONTHS_SHOWN));
        bindNightsChart(view.findViewById(R.id.chartNights), ClientStatsRepository.nightsByHotel(reservations));
    }

    private void bindSpendingChart(LineChart chart, ClientStatsRepository.Series series) {
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < series.values.size(); i++) {
            entries.add(new Entry(i, series.values.get(i)));
        }

        int gold = ContextCompat.getColor(requireContext(), R.color.hg_gold_dark);
        LineDataSet dataSet = new LineDataSet(entries, "Gasto");
        dataSet.setColor(gold);
        dataSet.setLineWidth(2.5f);
        dataSet.setCircleColor(gold);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(ContextCompat.getColor(requireContext(), R.color.hg_icon_bg));
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
        // Solo se rotulan los meses con gasto: con 12 puntos, los ceros llenarían el gráfico de "S/ 0"
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return value <= 0 ? "" : String.format(Locale.US, "%,.0f", value);
            }
        });

        XAxis xAxis = chart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(series.labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(series.labels.size());
        xAxis.setDrawGridLines(false);
        xAxis.setTextSize(9f);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray_nav));

        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisLeft().setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray_nav));
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setData(new LineData(dataSet));
        chart.animateY(800);
    }

    private void bindNightsChart(HorizontalBarChart chart, ClientStatsRepository.Series series) {
        // El gráfico horizontal dibuja el índice 0 abajo: se invierte para que el hotel con más noches quede arriba
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = series.values.size() - 1; i >= 0; i--) {
            entries.add(new BarEntry(entries.size(), series.values.get(i)));
            labels.add(series.labels.get(i));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Noches");
        dataSet.setColor(ContextCompat.getColor(requireContext(), R.color.hg_gold));
        dataSet.setValueTextSize(11f);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });

        XAxis xAxis = chart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(labels.size());
        xAxis.setDrawGridLines(false);
        xAxis.setTextSize(10f);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray_nav));

        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisLeft().setGranularity(1f);
        chart.getAxisLeft().setDrawLabels(false);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);

        // Alto proporcional al número de hoteles para que ninguna etiqueta se encime
        float density = getResources().getDisplayMetrics().density;
        chart.getLayoutParams().height = (int) ((labels.size() * 44 + 40) * density);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.6f);
        chart.setData(data);
        chart.animateY(800);
    }
}
