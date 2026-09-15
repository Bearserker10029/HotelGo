package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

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

        View.OnClickListener comingSoon = v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show();

        view.findViewById(R.id.menuPersonalInfo).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuVehicle).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuSettings).setOnClickListener(comingSoon);

        view.findViewById(R.id.btnLogout).setOnClickListener(v ->
                requireActivity().finish());
    }
}
