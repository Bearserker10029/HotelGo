package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

public class SuperadminUserDetailsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_user_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Volver a la lista de usuarios
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        // Lógica visual del Switch de estado de cuenta
        SwitchCompat switchUserStatus = view.findViewById(R.id.switchUserStatus);
        TextView tvAccountStatus = view.findViewById(R.id.tvAccountStatus);

        switchUserStatus.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                tvAccountStatus.setText("Activo");
                tvAccountStatus.setTextColor(requireContext().getColor(R.color.hg_green));
                Toast.makeText(requireContext(), "Usuario activado", Toast.LENGTH_SHORT).show();
            } else {
                tvAccountStatus.setText("Suspendido");
                tvAccountStatus.setTextColor(requireContext().getColor(R.color.hg_red));
                Toast.makeText(requireContext(), "Usuario suspendido", Toast.LENGTH_SHORT).show();
            }
        });
    }
}