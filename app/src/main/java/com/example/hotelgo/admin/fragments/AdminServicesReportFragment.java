package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ServiceReportAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.ServiceConsumptionRepository;
import com.example.hotelgo.model.HotelService;

import java.util.List;

/** Pestaña "Reportes": ingresos generados por los servicios adicionales, de menor a mayor (desde los consumos reales). */
public class AdminServicesReportFragment extends Fragment {

    private final Runnable alCambiar = this::render;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_services_report, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // FIX: es una pestaña del ViewPager de Servicios/Reportes: no se dibuja barra superior propia
        render();
    }

    @Override
    public void onStart() {
        super.onStart();
        ServiceConsumptionRepository.addListener(alCambiar);
    }

    @Override
    public void onStop() {
        ServiceConsumptionRepository.removeListener(alCambiar);
        super.onStop();
    }

    private void render() {
        if (!isAdded() || getView() == null) return;
        View view = getView();
        List<HotelService> report = ServiceConsumptionRepository.getRevenueReport(AdminHotelRepository.getHotelId());
        double total = 0;
        int uses = 0;
        for (HotelService s : report) {
            total += s.getRevenue();
            uses += s.getTimesUsed();
        }
        ((TextView) view.findViewById(R.id.tvReportTotal)).setText(AdminUi.money(total));
        ((TextView) view.findViewById(R.id.tvReportSummary)).setText(report.size() + " servicios con costo • "
                + uses + " consumos");

        RecyclerView rv = view.findViewById(R.id.rvReport);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new ServiceReportAdapter(report));
    }
}