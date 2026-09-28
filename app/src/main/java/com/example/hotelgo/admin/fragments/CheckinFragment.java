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
import com.example.hotelgo.adapter.CheckinAdapter;
import com.example.hotelgo.admin.viewmodel.AdminCheckinViewModel;
import com.example.hotelgo.model.CheckinGuest;

import java.util.List;

/**
 * Llegadas y salidas en RecyclerViews; cada botón pide confirmación,
 * marca la tarjeta como registrada (atenuada, botón con ✓) y actualiza
 * el contador. La carga y el registro se procesan en hilos de fondo
 * dentro del ViewModel, publicando con LiveData.
 */
public class CheckinFragment extends Fragment {

    private AdminCheckinViewModel viewModel;
    private CheckinAdapter arrivalsAdapter;
    private CheckinAdapter departuresAdapter;

    private TextView tvArrivalsCount;
    private TextView tvDeparturesCount;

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

        viewModel = new ViewModelProvider(this).get(AdminCheckinViewModel.class);

        tvArrivalsCount = view.findViewById(R.id.tvArrivalsCount);
        tvDeparturesCount = view.findViewById(R.id.tvDeparturesCount);

        arrivalsAdapter = new CheckinAdapter(this::confirmGuest);
        departuresAdapter = new CheckinAdapter(this::confirmGuest);

        RecyclerView rvArrivals = view.findViewById(R.id.rvArrivals);
        rvArrivals.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvArrivals.setAdapter(arrivalsAdapter);

        RecyclerView rvDepartures = view.findViewById(R.id.rvDepartures);
        rvDepartures.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvDepartures.setAdapter(departuresAdapter);

        // LiveData: llegadas
        viewModel.getLlegadas().observe(getViewLifecycleOwner(), lista -> {
            arrivalsAdapter.setItems(lista);
            actualizarContador(tvArrivalsCount, "Llegadas hoy", lista);
        });

        // LiveData: salidas
        viewModel.getSalidas().observe(getViewLifecycleOwner(), lista -> {
            departuresAdapter.setItems(lista);
            actualizarContador(tvDeparturesCount, "Salidas hoy", lista);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Al volver de la pantalla de cobro, las salidas cobradas aparecen como registradas
        viewModel.cargarDatos();
    }

    private void confirmGuest(CheckinGuest guest) {
        boolean esCheckin = CheckinGuest.TIPO_CHECKIN.equals(guest.getTipo());
        if (!esCheckin) {
            // El check-out se cierra con el cobro de la tarjeta (y cobros adicionales si los hay)
            Bundle args = new Bundle();
            args.putInt(AdminCheckoutChargeFragment.ARG_CHECKOUT_ID, guest.getId());
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_adminCheckinFragment_to_adminCheckoutChargeFragment, args);
            return;
        }
        String accion = esCheckin ? "Registrar check-in" : "Registrar check-out";

        new AlertDialog.Builder(requireContext())
                .setTitle(accion)
                .setMessage("¿Confirmas el " + guest.getTipo() + " de " + guest.getNombre() + "?")
                .setPositiveButton("Confirmar", (dialog, which) -> {
                    viewModel.confirmar(guest.getId());
                    Toast.makeText(requireContext(),
                            (esCheckin ? "Check-in" : "Check-out") + " registrado", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void actualizarContador(TextView counter, String etiqueta, List<CheckinGuest> lista) {
        int pendientes = 0;
        if (lista != null) {
            for (CheckinGuest g : lista) {
                if (!g.isRegistrado()) pendientes++;
            }
        }
        counter.setText(etiqueta + " (" + pendientes + ")");
    }
}
