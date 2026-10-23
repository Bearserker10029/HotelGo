package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ExtraChargeAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.admin.viewmodel.AdminReservationDetailViewModel;

import java.util.List;

/**
 * Pestaña "Cargos" del detalle de reserva: lista de solo lectura con los
 * cargos extra vinculados al checkout de la reserva.
 */
public class AdminReservationChargesFragment extends Fragment {

    private AdminReservationDetailViewModel viewModel;
    private ExtraChargeAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_reservation_charges, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Scope del host: mismo ViewModel que las demás pestañas del detalle
        viewModel = new ViewModelProvider(requireParentFragment())
                .get(AdminReservationDetailViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvExtraCharges);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        // null = solo lectura: el cobro se registra desde la pantalla de checkout
        adapter = new ExtraChargeAdapter(new java.util.ArrayList<>(), null);
        rv.setAdapter(adapter);

        viewModel.getCargos().observe(getViewLifecycleOwner(), cargos -> {
            if (cargos == null) return;
            adapter = new ExtraChargeAdapter(cargos, null);
            rv.setAdapter(adapter);

            TextView summary = view.findViewById(R.id.tvChargesSummary);
            if (cargos.isEmpty()) {
                summary.setText("Sin cargos adicionales registrados");
                summary.setTextColor(androidx.core.content.ContextCompat
                        .getColor(requireContext(), R.color.hg_gray));
            } else {
                double total = 0;
                for (com.example.hotelgo.model.ExtraCharge c : cargos) total += c.getAmount();
                summary.setText("Total de cargos extra: " + AdminUi.money(total));
                summary.setTextColor(androidx.core.content.ContextCompat
                        .getColor(requireContext(), R.color.hg_ink));
            }
        });
    }
}
