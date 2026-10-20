package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.viewmodel.AdminDashboardViewModel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pestaña "Ocupación": métricas del día (encabezado migrado del dashboard
 * antiguo) + BarChart con el conteo de habitaciones por tipo de
 * {@link com.example.hotelgo.data.RoomRepository#getAdminRooms()}.
 */
public class AdminDashboardOccupancyFragment extends Fragment {

    private AdminDashboardViewModel viewModel;
    private BarChart chart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_dashboard_occupancy, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        chart = view.findViewById(R.id.chartOccupancy);

        // Scope de activity: mismo ViewModel que el host y las demás pestañas
        viewModel = new ViewModelProvider(requireActivity()).get(AdminDashboardViewModel.class);

        viewModel.getStats().observe(getViewLifecycleOwner(), stats -> {
            if (stats == null) return;
            ((TextView) view.findViewById(R.id.tvOccupationPct)).setText(stats.ocupacion);
            ((TextView) view.findViewById(R.id.tvIncomeToday)).setText(stats.ingresosHoy);
            ((TextView) view.findViewById(R.id.tvCheckinsToday)).setText(String.valueOf(stats.checkinsHoy));
            ((TextView) view.findViewById(R.id.tvCheckoutsToday)).setText(String.valueOf(stats.checkoutsHoy));
        });

        viewModel.getOcupacionPorTipo().observe(getViewLifecycleOwner(), this::bindChart);
    }

    private void bindChart(@Nullable Map<String, Integer> porTipo) {
        if (porTipo == null || chart == null) return;

        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>(porTipo.keySet());
        for (int i = 0; i < labels.size(); i++) {
            Integer count = porTipo.get(labels.get(i));
            entries.add(new BarEntry(i, count == null ? 0 : count));
        }

        int gold = ContextCompat.getColor(requireContext(), R.color.hg_gold);
        int blue = ContextCompat.getColor(requireContext(), R.color.hg_blue);
        int green = ContextCompat.getColor(requireContext(), R.color.hg_green);
        int orange = ContextCompat.getColor(requireContext(), R.color.hg_orange);

        BarDataSet dataSet = new BarDataSet(entries, "Habitaciones");
        dataSet.setColors(gold, blue, green, orange);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
        dataSet.setValueTextSize(11f);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.7f);

        XAxis xAxis = chart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray_nav));
        // Etiquetas largas ("Doble Superior", "Deluxe Vista") rotadas para no encimarse
        xAxis.setTextSize(10f);
        xAxis.setLabelRotationAngle(-25f);
        xAxis.setLabelCount(labels.size());

        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray_nav));
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setExtraBottomOffset(22f);
        chart.setData(data);

        // FIX: la animación solo corre la primera vez; al volver de otra pestaña el
        // gráfico se dibuja directo (el flag vive en el ViewModel de la activity)
        if (viewModel.isBarChartAnimated()) {
            chart.invalidate();
        } else {
            chart.animateY(800);
            viewModel.setBarChartAnimated(true);
        }
    }
}