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
    private Runnable requestsListener;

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

        requestsListener = this::bindRequests;
        com.example.hotelgo.data.ServiceConsumptionRepository.addListener(requestsListener);
        viewModel.getBooking().observe(getViewLifecycleOwner(), booking -> bindRequests());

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

    @Override
    public void onDestroyView() {
        com.example.hotelgo.data.ServiceConsumptionRepository.removeListener(requestsListener);
        super.onDestroyView();
    }

    /** Los pedidos de esta reserva, cada uno con el siguiente paso del hotel: confirmar y luego entregar. */
    private void bindRequests() {
        View view = getView();
        com.example.hotelgo.model.Booking booking = viewModel.getBooking().getValue();
        if (view == null || booking == null) return;
        android.widget.LinearLayout box = view.findViewById(R.id.llServiceRequests);
        box.removeAllViews();
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        for (com.example.hotelgo.firestore.ConsumoServicioDto pedido
                : com.example.hotelgo.data.ServiceConsumptionRepository.getRequests(
                        com.example.hotelgo.data.AdminHotelRepository.getHotelId())) {
            if (!booking.getCodigo().equals(pedido.getReservationCode())) continue;
            TextView row = requestRow(box, pad);
            row.setText(pedido.getNombreServicio() + " • "
                    + (pedido.getPrecio() > 0 ? AdminUi.money(pedido.getPrecio()) : "Gratis")
                    + "\n" + com.example.hotelgo.util.ServiceStatus.label(pedido.getEstado()));
            if (com.example.hotelgo.firestore.ConsumoServicioDto.ENTREGADO.equals(pedido.getEstado())) continue;
            boolean pendiente = com.example.hotelgo.firestore.ConsumoServicioDto.PEDIDO.equals(pedido.getEstado());
            com.google.android.material.button.MaterialButton next =
                    new com.google.android.material.button.MaterialButton(requireContext());
            next.setText(pendiente ? "Confirmar" : "Marcar entregado");
            next.setOnClickListener(v -> {
                v.setEnabled(false);
                com.example.hotelgo.firestore.ConsumoServicioFirestore.actualizarEstado(pedido.getId(),
                        pendiente ? com.example.hotelgo.firestore.ConsumoServicioDto.CONFIRMADO
                                : com.example.hotelgo.firestore.ConsumoServicioDto.ENTREGADO,
                        new com.example.hotelgo.firestore.ConsumoServicioFirestore.OnResultado() {
                            @Override public void onListo() { }
                            @Override public void onError(Exception e) {
                                if (!isAdded()) return;
                                v.setEnabled(true);
                                android.widget.Toast.makeText(requireContext(), "No se pudo actualizar el pedido",
                                        android.widget.Toast.LENGTH_SHORT).show();
                            }
                        });
            });
            box.addView(next);
        }
        if (box.getChildCount() == 0) requestRow(box, pad).setText("El huésped no ha pedido servicios");
    }

    private TextView requestRow(android.widget.LinearLayout box, int pad) {
        TextView row = new TextView(requireContext());
        row.setBackgroundResource(R.drawable.bg_card);
        row.setPadding(pad, pad, pad, pad);
        row.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.hg_ink));
        row.setTextSize(14);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = pad / 2;
        box.addView(row, lp);
        return row;
    }
}
