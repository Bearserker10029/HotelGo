package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.NewTripWorker;
import com.example.hotelgo.model.MenuRow;

import java.util.Arrays;

public class ProfileFragment extends Fragment {

    public ProfileFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvOptions = view.findViewById(R.id.rvProfileOptions);
        rvOptions.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOptions.setAdapter(new MenuRowAdapter(R.layout.item_driver_menu_row, Arrays.asList(
                new MenuRow(R.drawable.ic_person, "Información Personal", () ->
                        Navigation.findNavController(view)
                                .navigate(R.id.action_driverProfileFragment_to_driverPersonalInfoFragment)),
                new MenuRow(R.drawable.ic_taxi, "Mi Vehículo", () ->
                        Navigation.findNavController(view)
                                .navigate(R.id.action_driverProfileFragment_to_driverVehicleFragment)),
                new MenuRow(R.drawable.ic_help, "Configuración", () ->
                        Navigation.findNavController(view)
                                .navigate(R.id.action_driverProfileFragment_to_driverSettingsFragment)))));

        // Logout: dejar de estar en línea y cancelar el pedido simulado pendiente
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            DriverPreferences.set(requireContext(), DriverPreferences.KEY_ONLINE, false);
            NewTripWorker.cancel(requireContext());
            requireActivity().finish();
        });
    }
}
