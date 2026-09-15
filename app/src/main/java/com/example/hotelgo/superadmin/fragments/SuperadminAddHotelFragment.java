package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class SuperadminAddHotelFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_add_hotel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Volver a la lista de hoteles
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        // Generar la fecha actual dinámicamente con la zona horaria de Lima (PET)
        TextView tvRegistrationDate = view.findViewById(R.id.tvRegistrationDate);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        sdf.setTimeZone(TimeZone.getTimeZone("America/Lima"));
        tvRegistrationDate.setText(sdf.format(new Date()));

        // Selector de Administrador (Simulado por ahora)
        view.findViewById(R.id.btnSelectAdmin).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Abriendo lista de usuarios...", Toast.LENGTH_SHORT).show());

        // Botón Registrar Hotel
        view.findViewById(R.id.btnRegisterHotel).setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Hotel registrado exitosamente", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();
        });
    }

}