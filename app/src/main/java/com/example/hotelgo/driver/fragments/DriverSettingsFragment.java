package com.example.hotelgo.driver.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

public class DriverSettingsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> 
                Navigation.findNavController(v).navigateUp());

        Switch switchDark = view.findViewById(R.id.switchDark);
        switchDark.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Toast.makeText(requireContext(), isChecked ? "Modo oscuro activado" : "Modo oscuro desactivado", Toast.LENGTH_SHORT).show();
        });

        view.findViewById(R.id.btnDeleteAccount).setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar cuenta")
                .setMessage("¿Estás seguro de que deseas eliminar tu cuenta permanentemente?")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    Toast.makeText(requireContext(), "Cuenta eliminada", Toast.LENGTH_SHORT).show();
                    // Navigation logic to login
                })
                .setNegativeButton("Cancelar", null)
                .show();
        });
    }
}
