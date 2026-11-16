package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.DriverAccountRepository;
import com.example.hotelgo.model.DriverAccount;

/**
 * Vehículo del taxista en solo lectura (placaAuto y fotoAutoUrl obtenidos de GET /api/taxistas/me).
 */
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

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        renderVehicle(view, DriverAccountRepository.getCached(requireContext()));

        DriverAccountRepository.fetchMyProfile(requireContext(), account -> {
            if (!isAdded() || getView() == null) return;
            renderVehicle(getView(), account);
        });
    }

    private void renderVehicle(View root, DriverAccount account) {
        TextView tvPlate = root.findViewById(R.id.tvLicensePlate);
        ImageView imgVehicle = root.findViewById(R.id.imgVehicle);

        tvPlate.setText(account.vehiclePlate != null ? account.vehiclePlate : "-");
        DriverAccountRepository.loadImage(imgVehicle, account.vehiclePhotoUrl);
    }
}
