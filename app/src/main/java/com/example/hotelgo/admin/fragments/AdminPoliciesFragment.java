package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.model.Hotel;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class AdminPoliciesFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.admin_policies, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        Hotel hotel = AdminHotelRepository.getHotel();
        if (hotel == null) {
            Toast.makeText(requireContext(), "Aún no tienes un hotel asignado", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        SwitchMaterial pets = view.findViewById(R.id.switchPets);
        SwitchMaterial children = view.findViewById(R.id.switchChildren);
        SwitchMaterial accessible = view.findViewById(R.id.switchAccessible);
        EditText transferMinimum = view.findViewById(R.id.etTransferMinimum);
        pets.setChecked(hotel.isPetsAllowed());
        children.setChecked(hotel.isChildrenAllowed());
        accessible.setChecked(hotel.isAccessible());
        if (hotel.getTaxiMinAmount() > 0) {
            transferMinimum.setText(String.format(java.util.Locale.US, "%.2f", hotel.getTaxiMinAmount()));
        }
        ((TextView) view.findViewById(R.id.tvPoliciesHotel)).setText(hotel.getName());
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.btnSavePolicies).setOnClickListener(v -> {
            Double minimo = amount(transferMinimum);
            if (minimo == null) return;
            hotel.setPetsAllowed(pets.isChecked());
            hotel.setChildrenAllowed(children.isChecked());
            hotel.setAccessible(accessible.isChecked());
            // Vacío o 0 = el traslado siempre se cobra; con monto, es gratis al alcanzarlo
            hotel.setTaxiMinAmount(minimo);
            HotelRepository.savePolicies(hotel);
            // El cliente solo ve la opción de taxi si el hotel tiene un servicio de traslado (ícono Aeropuerto o
            // Traslado, disponible): sin él, esta política no hace nada y nadie lo notaba
            boolean hayTraslado = com.example.hotelgo.data.HotelServiceRepository
                    .transferForHotel(hotel.getId(), false) != null;
            Toast.makeText(requireContext(), hayTraslado ? "Políticas guardadas"
                    : "Políticas guardadas. Para ofrecer taxi crea un servicio con ícono «Aeropuerto» en Mi hotel › Servicios",
                    hayTraslado ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG).show();
            Navigation.findNavController(v).navigateUp();
        });
    }

    /** Monto escrito (vacío = 0), o null si no es válido. */
    private static Double amount(EditText field) {
        String text = field.getText().toString().trim().replace(',', '.');
        if (text.isEmpty()) return 0.0;
        try {
            double value = Double.parseDouble(text);
            if (value >= 0 && value <= 100000) {
                if (text.contains(".") && text.length() - text.indexOf('.') - 1 > 2) {
                    field.setError("Máximo 2 decimales");
                    return null;
                }
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        field.setError("Ingresa un monto válido");
        return null;
    }
}
