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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.CheckinAdapter;
import com.example.hotelgo.admin.viewmodel.AdminCheckinViewModel;
import com.example.hotelgo.model.CheckinGuest;

import java.util.List;

/**
 * Pestaña "Check-in" de Recepción: lista SOLO las llegadas del día.
 * Las salidas viven en AdminCheckoutListFragment (pestaña Check-out).
 * Mismo ViewModel del host (scope de activity) para compartir estado con las badges.
 */
public class CheckinFragment extends Fragment {

    private AdminCheckinViewModel viewModel;
    private CheckinAdapter arrivalsAdapter;
    private TextView tvArrivalsCount;

    public CheckinFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_chekin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // FIX: mismo ViewModel que el host y la pestaña Check-out (antes creaba uno propio)
        viewModel = new ViewModelProvider(requireActivity()).get(AdminCheckinViewModel.class);

        tvArrivalsCount = view.findViewById(R.id.tvArrivalsCount);

        arrivalsAdapter = new CheckinAdapter(this::confirmGuest);

        RecyclerView rvArrivals = view.findViewById(R.id.rvArrivals);
        rvArrivals.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvArrivals.setAdapter(arrivalsAdapter);

        viewModel.getLlegadas().observe(getViewLifecycleOwner(), lista -> {
            arrivalsAdapter.setItems(lista);
            actualizarContador(lista);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.cargarDatos();
    }

    /** El check-in se confirma con un diálogo; el check-out se cobra (otra pestaña). */
    private void confirmGuest(CheckinGuest guest) {
        if (guest.isRegistrado()) return;

        new AlertDialog.Builder(requireContext())
                .setTitle("Registrar check-in")
                .setMessage("¿Confirmas el check-in de " + guest.getNombre() + "?")
                .setPositiveButton("Confirmar", (dialog, which) -> {
                    viewModel.confirmar(guest.getId());
                    Toast.makeText(requireContext(), "Check-in registrado", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void actualizarContador(List<CheckinGuest> lista) {
        int pendientes = 0;
        if (lista != null) {
            for (CheckinGuest g : lista) {
                if (!g.isRegistrado()) pendientes++;
            }
        }
        tvArrivalsCount.setText("Llegadas de hoy (" + pendientes + ")");
    }
}