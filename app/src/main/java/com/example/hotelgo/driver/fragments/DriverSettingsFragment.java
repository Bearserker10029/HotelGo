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

        // Dentro del host de Perfil, volver = regresar a la pestaña Perfil
        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (getParentFragment() instanceof DriverProfileHostFragment) {
                ((DriverProfileHostFragment) getParentFragment())
                        .showPage(DriverProfileHostFragment.PAGE_PROFILE);
            } else {
                Navigation.findNavController(v).navigateUp();
            }
        });

        bindSwitch(view, R.id.switchPush, DriverPreferences.KEY_PUSH, true,
                "Notificaciones activadas", "Notificaciones desactivadas");
        bindSwitch(view, R.id.switchPromo, DriverPreferences.KEY_PROMO, false,
                "Recibirás promociones", "No recibirás promociones");
        // Correos y datos de uso son preferencias de la cuenta: se guardan y se enviarán al backend (Lab 6)
        bindSwitch(view, R.id.switchData, DriverPreferences.KEY_DATA_SAVER, false,
                "Compartirás datos de uso anónimos", "No se compartirán datos de uso");
        // Modo oscuro: la app aún no tiene tema oscuro, así que el switch queda deshabilitado (no finge un efecto)
        Switch swDark = view.findViewById(R.id.switchDark);
        swDark.setChecked(false);
        swDark.setEnabled(false);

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
