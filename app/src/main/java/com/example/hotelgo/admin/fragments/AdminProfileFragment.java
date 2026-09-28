package com.example.hotelgo.admin.fragments;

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

public class AdminProfileFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        View.OnClickListener comingSoon = v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show();

        view.findViewById(R.id.btnEditPhoto).setOnClickListener(comingSoon);
        view.findViewById(R.id.btnEditProfile).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuPersonalData).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuHotelSettings).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_adminProfileFragment_to_adminHotelFragment));
        view.findViewById(R.id.menuStaffManagement).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuHelp).setOnClickListener(comingSoon);

        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            // Reutilizamos el login general si existe, o volvemos atrás
            Toast.makeText(requireContext(), "Cerrando sesión...", Toast.LENGTH_SHORT).show();
            requireActivity().finish();
        });
    }
}
