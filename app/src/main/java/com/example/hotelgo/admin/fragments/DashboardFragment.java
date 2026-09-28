package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ActivityAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.admin.viewmodel.AdminDashboardViewModel;
import com.example.hotelgo.model.PendingCheckout;

public class DashboardFragment extends Fragment {

    private AdminDashboardViewModel viewModel;
    private ActivityAdapter adapter;

    public DashboardFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                              Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(AdminDashboardViewModel.class);

        RecyclerView rvActivity = view.findViewById(R.id.rvActivity);
        rvActivity.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ActivityAdapter(requireContext(), item ->
                new AlertDialog.Builder(requireContext())
                        .setTitle(item.getTituloBadge())
                        .setMessage(item.getDescripcion() + "\n\n" + item.getTiempo())
                        .setPositiveButton("Cerrar", null)
                        .show());
        rvActivity.setAdapter(adapter);

        // LiveData: métricas del hotel
        viewModel.getStats().observe(getViewLifecycleOwner(), stats -> {
            if (stats == null) return;
            TextView tvOccupation = view.findViewById(R.id.tvOccupationPct);
            TextView tvIncome = view.findViewById(R.id.tvIncomeToday);
            TextView tvCheckins = view.findViewById(R.id.tvCheckinsToday);
            TextView tvCheckouts = view.findViewById(R.id.tvCheckoutsToday);

            tvOccupation.setText(stats.ocupacion);
            tvIncome.setText(stats.ingresosHoy);
            tvCheckins.setText(String.valueOf(stats.checkinsHoy));
            tvCheckouts.setText(String.valueOf(stats.checkoutsHoy));
        });

        // LiveData: actividad reciente
        viewModel.getActividades().observe(getViewLifecycleOwner(),
                items -> adapter.setItems(items));

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            // El gráfico semanal queda atenuado mientras "cargan" los datos
            view.findViewById(R.id.rvActivity).setAlpha(Boolean.TRUE.equals(loading) ? 0.4f : 1f);
        });

        // LiveData: alerta de checkout hecho desde la app, pendiente de cobro
        viewModel.getAlertasCheckout().observe(getViewLifecycleOwner(), alertas -> {
            View card = view.findViewById(R.id.cardCheckoutAlert);
            if (alertas == null || alertas.isEmpty()) {
                card.setVisibility(View.GONE);
                return;
            }
            PendingCheckout primera = alertas.get(0);
            card.setVisibility(View.VISIBLE);
            ((TextView) view.findViewById(R.id.tvCheckoutAlertTitle)).setText(alertas.size() == 1
                    ? "Checkout pendiente de cobro"
                    : alertas.size() + " checkouts pendientes de cobro");
            ((TextView) view.findViewById(R.id.tvCheckoutAlertBody)).setText(
                    primera.getGuestName() + " hizo checkout desde la app • " + AdminUi.money(primera.getStayAmount()));
            card.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putInt(AdminCheckoutChargeFragment.ARG_CHECKOUT_ID, primera.getId());
                Navigation.findNavController(v)
                        .navigate(R.id.action_adminDashboardFragment_to_adminCheckoutChargeFragment, args);
            });
        });

        view.findViewById(R.id.btnAdminAvatar).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_adminDashboardFragment_to_adminProfileFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresca la alerta: un cliente pudo hacer checkout o se pudo cobrar mientras tanto
        viewModel.cargarDatos();
    }
}
