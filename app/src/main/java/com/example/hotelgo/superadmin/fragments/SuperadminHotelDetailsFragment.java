package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminReservationAdapter;
import com.example.hotelgo.data.SuperadminReservationRepository;

public class SuperadminHotelDetailsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_hotel_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Volver a la lista de hoteles
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        // Acción del botón flotante "Extraer Reporte"
        view.findViewById(R.id.btnExtractReport).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Generando reporte de reservas...", Toast.LENGTH_SHORT).show());

        // Configuración del RecyclerView de reservas
        RecyclerView rvReservations = view.findViewById(R.id.rvSuperadminReservations);
        rvReservations.setLayoutManager(new LinearLayoutManager(requireContext()));

        rvReservations.setAdapter(new SuperadminReservationAdapter(
                SuperadminReservationRepository.getReservations(),
                requireContext(),
                reservation -> Toast.makeText(requireContext(), "Reserva: " + reservation.getReservationCode(), Toast.LENGTH_SHORT).show()
        ));
    }
}