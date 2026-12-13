package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.HotelServiceAdapter;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.HotelServiceRepository;
import com.example.hotelgo.model.HotelService;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

/** Pestaña "Servicios": lo que ofrece el hotel (wifi, desayuno, spa, traslados…). */
public class AdminServicesFragment extends Fragment {

    private RecyclerView rv;
    private Runnable alMostrar;

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (alMostrar != null) HotelServiceRepository.removeListener(alMostrar);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_services, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // FIX: es una pestaña del ViewPager de Servicios/Reportes: no se dibuja barra superior propia

        NavController nav = NavHostFragment.findNavController(this);
        rv = view.findViewById(R.id.rvServices);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        alMostrar = () -> {
            if (!isAdded() || getView() == null) return;
            List<HotelService> services = new ArrayList<>(loadServices());
            rv.setAdapter(new HotelServiceAdapter(services, service -> {
                Bundle args = new Bundle();
                args.putInt(AdminServiceFormFragment.ARG_SERVICE_ID, service.getId());
                nav.navigate(R.id.adminServiceFormFragment, args);
            }));
        };
        alMostrar.run();
        // Los servicios llegan de Firestore: la lista se vuelve a dibujar cuando cambian
        HotelServiceRepository.addListener(alMostrar);
        AdminHotelRepository.migrarServiciosLocales();

        // FAB "+ Nuevo servicio"
        FloatingActionButton fabAddService = view.findViewById(R.id.fabAddService);
        fabAddService.setOnClickListener(v -> nav.navigate(R.id.adminServiceFormFragment));
    }

    private List<HotelService> loadServices() {
        AdminHotelRepository.initServices(requireContext());
        // Incluye los deshabilitados (el adaptador les muestra la etiqueta "Deshabilitado")
        return new ArrayList<>(AdminHotelRepository.getServices());
    }
}
