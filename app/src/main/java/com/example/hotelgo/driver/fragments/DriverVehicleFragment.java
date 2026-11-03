package com.example.hotelgo.driver.fragments;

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

public class DriverVehicleFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_vehicle, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(this::goBack);

        view.findViewById(R.id.btnSave).setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Vehículo guardado correctamente", Toast.LENGTH_SHORT).show();
            goBack(v);
        });
    }

    /** Dentro del host de Perfil, volver = regresar a la pestaña Perfil. */
    private void goBack(View v) {
        if (getParentFragment() instanceof DriverProfileHostFragment) {
            ((DriverProfileHostFragment) getParentFragment())
                    .showPage(DriverProfileHostFragment.PAGE_PROFILE);
        } else {
            Navigation.findNavController(v).navigateUp();
        }
    }
}
