package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.network.dto.TaxistaDto;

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

        TaxistaDto perfil = DriverPreferences.getDriverProfile(requireContext());
        if (perfil != null) {
            EditText etPlate = view.findViewById(R.id.etLicensePlate);
            EditText etBrand = view.findViewById(R.id.etBrand);
            EditText etModel = view.findViewById(R.id.etModel);
            EditText etColor = view.findViewById(R.id.etColor);
            if (etPlate != null && perfil.placaAuto != null) etPlate.setText(perfil.placaAuto);
            if (etBrand != null && perfil.marcaAuto != null) etBrand.setText(perfil.marcaAuto);
            if (etModel != null && perfil.modeloAuto != null) etModel.setText(perfil.modeloAuto);
            if (etColor != null && perfil.colorAuto != null) etColor.setText(perfil.colorAuto);
        }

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
