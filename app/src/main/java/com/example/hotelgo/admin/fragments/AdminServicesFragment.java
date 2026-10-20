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
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.model.HotelService;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/** Servicios que ofrece el hotel (wifi, desayuno, spa…) y si tienen costo. */
public class AdminServicesFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_services, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminUi.bindTopBar(view, "Servicios", "Toca un servicio para editarlo");

        NavController nav = NavHostFragment.findNavController(this);
        RecyclerView rv = view.findViewById(R.id.rvServices);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new HotelServiceAdapter(loadServices(), service -> {
            Bundle args = new Bundle();
            args.putInt(AdminServiceFormFragment.ARG_SERVICE_ID, service.getId());
            nav.navigate(R.id.action_adminServicesFragment_to_adminServiceFormFragment, args);
        }));

        // NUEVO: FAB "+ Nuevo servicio" (misma navegación que el botón inferior anterior)
        FloatingActionButton fabAddService = view.findViewById(R.id.fabAddService);
        fabAddService.setOnClickListener(v ->
                nav.navigate(R.id.action_adminServicesFragment_to_adminServiceFormFragment));
    }

    /**
     * Lab 5: los servicios salen del repositorio, que se hidrata desde el caché local al abrir
     * AdminActivity (idempotente: aquí es solo un respaldo). Así la lista, la edición y el reporte
     * de ingresos comparten la misma fuente. TODO(Lab6-Firebase): reemplazar por Firebase.
     */
    private List<HotelService> loadServices() {
        AdminHotelRepository.initServices(requireContext());
        return AdminHotelRepository.getServices();
    }
}