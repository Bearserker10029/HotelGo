package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TripHistoryAdapter;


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

        List<com.example.hotelgo.model.TaxiService> allServices = com.example.hotelgo.data.TaxiRepository.getHotelServices();
        List<com.example.hotelgo.model.TaxiService> historial = new java.util.ArrayList<>();
        for (com.example.hotelgo.model.TaxiService service : allServices) {
            if (com.example.hotelgo.model.TaxiService.FINALIZADO.equals(service.getStatus())) {
                historial.add(service);
            }
        }
        
        // Si no hay muchos en FINALIZADO, los mostramos todos para que no se vea vacío en este mock
        if (historial.isEmpty()) {
            historial.addAll(allServices);
        }

        RecyclerView rvTripHistory = view.findViewById(R.id.rvTripHistory);
        rvTripHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTripHistory.setAdapter(new TripHistoryAdapter(historial, requireContext(), trip -> {
            // El Adapter dispara esta interfaz y el Fragment decide qué hacer (ej. mostrar detalle)
            android.widget.Toast.makeText(requireContext(), "Detalle del viaje: " + trip.getCode(), android.widget.Toast.LENGTH_SHORT).show();
        }));
    }
}
