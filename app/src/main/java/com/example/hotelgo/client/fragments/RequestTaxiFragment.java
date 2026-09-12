package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

public class RequestTaxiFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_request_taxi, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnCallDriver).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Llamando al conductor…", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.btnMessageDriver).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.btnConfirmTaxi).setOnClickListener(v -> {
            Toast.makeText(requireContext(), "¡Taxi solicitado! Te avisaremos cuando esté en camino.",
                    Toast.LENGTH_LONG).show();
            Navigation.findNavController(v).navigateUp();
        });
    }
}
