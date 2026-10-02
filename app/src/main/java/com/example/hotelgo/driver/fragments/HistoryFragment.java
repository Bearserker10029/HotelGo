package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TripHistoryAdapter;
import com.example.hotelgo.model.TripRecord;


import java.util.Arrays;
import java.util.List;

public class HistoryFragment extends Fragment {

    public HistoryFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        List<TripRecord> historial = Arrays.asList(
                new TripRecord("TX-2025-0838", "Kuntur Wasi Boutique → Aeropuerto Alejandro Velasco Astete", "Hoy, 09:15 am • Completado", 45),
                new TripRecord("TX-2025-0839", "Aeropuerto Alejandro Velasco Astete → Casa Andina Premium", "Hoy, 11:40 am • Completado", 50),
                new TripRecord("TX-2025-0840", "Palacio del Inka → Aeropuerto Alejandro Velasco Astete", "Hoy, 02:30 pm • Completado", 50),
                new TripRecord("TX-2025-0831", "Tierra Viva Cusco → Aeropuerto de Chinchero", "Ayer, 04:45 pm • Completado", 85),
                new TripRecord("TX-2025-0829", "Aeropuerto Alejandro Velasco Astete → Mirador de los Apus", "Ayer, 10:20 am • Completado", 45),
                new TripRecord("TX-2025-0824", "Kuntur Wasi Boutique → Aeropuerto Alejandro Velasco Astete", "Sáb, 06:10 pm • Completado", 45),
                new TripRecord("TX-2025-0820", "Casa Andina Premium → Aeropuerto de Chinchero", "Sáb, 08:00 am • Completado", 60));

        view.findViewById(R.id.llRatingBadge).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(
                        R.id.action_driverHistoryFragment_to_driverRatingsFragment));

        RecyclerView rvTripHistory = view.findViewById(R.id.rvTripHistory);
        rvTripHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTripHistory.setAdapter(new TripHistoryAdapter(historial, requireContext(), trip -> {
            // El Adapter dispara esta interfaz y el Fragment decide qué hacer (ej. mostrar detalle)
            android.widget.Toast.makeText(requireContext(), "Detalle del viaje: " + trip.getCode(), android.widget.Toast.LENGTH_SHORT).show();
        }));
    }
}
