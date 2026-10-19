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
import com.example.hotelgo.data.local.DriverPreferences;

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

        bindSwitch(view, R.id.switchPush, DriverPreferences.KEY_PUSH, true,
                "Notificaciones activadas", "Notificaciones desactivadas");
        bindSwitch(view, R.id.switchPromo, DriverPreferences.KEY_PROMO, false,
                "Recibirás promociones", "No recibirás promociones");
        // Modo oscuro y ahorro de datos: solo se guardan; se aplican en el Hito 6 (ver HITO5_TAXISTA.md §5.6)
        bindSwitch(view, R.id.switchDark, DriverPreferences.KEY_DARK, false,
                "Modo oscuro activado", "Modo oscuro desactivado");
        bindSwitch(view, R.id.switchData, DriverPreferences.KEY_DATA_SAVER, false,
                "Ahorro de datos activado", "Ahorro de datos desactivado");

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

    private void bindSwitch(View view, int switchId, String key, boolean defaultValue,
                            String onMessage, String offMessage) {
        Switch sw = view.findViewById(switchId);
        sw.setChecked(DriverPreferences.get(requireContext(), key, defaultValue));
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            DriverPreferences.set(requireContext(), key, isChecked);
            Toast.makeText(requireContext(), isChecked ? onMessage : offMessage, Toast.LENGTH_SHORT).show();
        });
    }
}
