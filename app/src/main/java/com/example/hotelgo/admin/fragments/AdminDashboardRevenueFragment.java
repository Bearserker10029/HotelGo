package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.viewmodel.AdminDashboardViewModel;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
import java.util.List;

/** Pestaña "Ingresos": LineChart con los ingresos de los últimos 6 meses. */
public class AdminDashboardRevenueFragment extends Fragment {

    /** Etiquetas de los últimos {@code n} meses, terminando en el actual. */
    private static List<String> ultimosMeses(int n) {
        List<String> meses = new ArrayList<>();
        java.time.format.DateTimeFormatter formato =
                java.time.format.DateTimeFormatter.ofPattern("MMM", new java.util.Locale("es", "PE"));
        for (int i = n - 1; i >= 0; i--) meses.add(java.time.YearMonth.now().minusMonths(i).format(formato));
        return meses;
    }

    private AdminDashboardViewModel viewModel;
    private LineChart chart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_dashboard_revenue, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        chart = view.findViewById(R.id.chartRevenue);

        // Scope de activity: mismo ViewModel que el host y las demás pestañas
        viewModel = new ViewModelProvider(requireActivity()).get(AdminDashboardViewModel.class);

        viewModel.getIngresosPorMes().observe(getViewLifecycleOwner(), this::bindChart);
    }

    private void bindChart(@Nullable List<Float> ingresos) {
        if (ingresos == null || chart == null) return;

        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < ingresos.size(); i++) {
            entries.add(new Entry(i, ingresos.get(i)));
        }

        int green = ContextCompat.getColor(requireContext(), R.color.hg_green);
        int fill = ContextCompat.getColor(requireContext(), R.color.hg_badge_green_bg);

        LineDataSet dataSet = new LineDataSet(entries, "Ingresos");
        dataSet.setColor(green);
        dataSet.setLineWidth(2.5f);
        dataSet.setCircleColor(green);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawValues(true);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
        dataSet.setValueTextSize(10f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(fill);

        XAxis xAxis = chart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(ultimosMeses(ingresos.size())));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray_nav));

        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray_nav));
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setData(new LineData(dataSet));

        // FIX: animación solo la primera vez; al volver de otra pestaña se dibuja directo
        if (viewModel.isLineChartAnimated()) {
            chart.invalidate();
        } else {
            chart.animateY(800);
            viewModel.setLineChartAnimated(true);
        }
    }
}