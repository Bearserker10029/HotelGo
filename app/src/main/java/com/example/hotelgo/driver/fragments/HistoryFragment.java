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
import com.example.hotelgo.model.TripHistory;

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

        List<TripHistory> historial = Arrays.asList(
                new TripHistory("Aeropuerto → Miraflores", "Hoy, 09:30 am", "S/ 45"),
                new TripHistory("San Isidro → Barranco", "Hoy, 11:00 am", "S/ 32"),
                new TripHistory("Miraflores → Aeropuerto", "Ayer, 02:15 pm", "S/ 50"),
                new TripHistory("La Molina → San Borja", "Ayer, 04:45 pm", "S/ 28"),
                new TripHistory("Chorrillos → Miraflores", "Lun, 08:10 am", "S/ 35"),
                new TripHistory("Surco → La Molina", "Lun, 10:30 am", "S/ 22")
        );

        RecyclerView rvTripHistory = view.findViewById(R.id.rvTripHistory);
        rvTripHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTripHistory.setAdapter(new TripHistoryAdapter(historial, requireContext()));
    }
}
