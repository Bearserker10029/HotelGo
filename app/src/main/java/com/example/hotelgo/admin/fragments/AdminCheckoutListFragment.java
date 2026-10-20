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
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.CheckinAdapter;
import com.example.hotelgo.admin.viewmodel.AdminCheckinViewModel;
import com.example.hotelgo.model.CheckinGuest;

import java.util.List;

/**
 * Pestaña "Check-out" de Recepción: lista las salidas del día (checkouts pendientes
 * de cobro). Tocar una salida abre la pantalla de cobro apilada sobre este host;
 * el back vuelve a la lista, que se recarga en onResume.
 */
public class AdminCheckoutListFragment extends Fragment {

    private AdminCheckinViewModel viewModel;
    private CheckinAdapter adapter;
    private TextView tvDeparturesCount;

    public AdminCheckoutListFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_checkout_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Mismo ViewModel del host (scope de activity): comparte datos con CheckinFragment
        viewModel = new ViewModelProvider(requireActivity()).get(AdminCheckinViewModel.class);

        tvDeparturesCount = view.findViewById(R.id.tvDeparturesCount);
        adapter = new CheckinAdapter(this::abrirCobro);

        RecyclerView rvDepartures = view.findViewById(R.id.rvDepartures);
        rvDepartures.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvDepartures.setAdapter(adapter);

        viewModel.getSalidas().observe(getViewLifecycleOwner(), lista -> {
            adapter.setItems(lista);
            actualizarContador(lista);
            View empty = view.findViewById(R.id.tvDeparturesEmpty);
            boolean vacia = lista == null || lista.isEmpty();
            empty.setVisibility(vacia ? View.VISIBLE : View.GONE);
            rvDepartures.setVisibility(vacia ? View.GONE : View.VISIBLE);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Al volver del cobro, la salida cobrada aparece como registrada
        viewModel.cargarDatos();
    }

    /** El check-out se cierra con el cobro de la tarjeta del huésped. */
    private void abrirCobro(CheckinGuest guest) {
        if (guest.isRegistrado()) return;
        Bundle args = new Bundle();
        args.putInt(AdminCheckoutChargeFragment.ARG_CHECKOUT_ID, guest.getId());
        Navigation.findNavController(requireView())
                .navigate(R.id.action_adminCheckinFragment_to_adminCheckoutChargeFragment, args);
    }

    private void actualizarContador(List<CheckinGuest> lista) {
        int pendientes = 0;
        if (lista != null) {
            for (CheckinGuest g : lista) {
                if (!g.isRegistrado()) pendientes++;
            }
        }
        tvDeparturesCount.setText("Salidas de hoy (" + pendientes + ")");
    }
}