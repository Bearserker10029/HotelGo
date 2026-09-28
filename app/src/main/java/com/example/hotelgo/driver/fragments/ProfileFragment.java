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

        view.findViewById(R.id.menuPersonalInfo).setOnClickListener(v -> 
            Navigation.findNavController(view).navigate(R.id.action_driverProfileFragment_to_driverPersonalInfoFragment));
            
        view.findViewById(R.id.menuVehicle).setOnClickListener(v -> 
            Navigation.findNavController(view).navigate(R.id.action_driverProfileFragment_to_driverVehicleFragment));
            
        view.findViewById(R.id.menuSettings).setOnClickListener(v -> 
            Navigation.findNavController(view).navigate(R.id.action_driverProfileFragment_to_driverSettingsFragment));

        view.findViewById(R.id.btnLogout).setOnClickListener(v ->
                requireActivity().finish());
    }
}
