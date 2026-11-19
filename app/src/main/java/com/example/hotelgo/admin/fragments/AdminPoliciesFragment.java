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
        SwitchMaterial taxiPets = view.findViewById(R.id.switchTaxiPets);
        SwitchMaterial taxiChildren = view.findViewById(R.id.switchTaxiChildren);
        SwitchMaterial taxiAccessible = view.findViewById(R.id.switchTaxiAccessible);
        EditText minimum = view.findViewById(R.id.etTaxiMinimum);
        pets.setChecked(hotel.isPetsAllowed());
        children.setChecked(hotel.isChildrenAllowed());
        accessible.setChecked(hotel.isAccessible());
        taxiPets.setChecked(hotel.isTaxiPetsAllowed());
        taxiChildren.setChecked(hotel.isTaxiChildrenAllowed());
        taxiAccessible.setChecked(hotel.isTaxiAccessible());
        minimum.setText(hotel.getTaxiMinAmount() > 0 ? String.valueOf(hotel.getTaxiMinAmount()) : "");
        ((TextView) view.findViewById(R.id.tvPoliciesHotel)).setText(hotel.getName());
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.btnSavePolicies).setOnClickListener(v -> {
            double min = 0;
            try {
                String value = minimum.getText().toString().trim();
                if (!value.isEmpty()) min = Double.parseDouble(value);
            } catch (NumberFormatException e) {
                minimum.setError("Ingresa un monto válido");
                return;
            }
            if (min < 0) {
                minimum.setError("El monto no puede ser negativo");
                return;
            }
            hotel.setPetsAllowed(pets.isChecked());
            hotel.setChildrenAllowed(children.isChecked());
            hotel.setAccessible(accessible.isChecked());
            hotel.setTaxiPetsAllowed(taxiPets.isChecked());
            hotel.setTaxiChildrenAllowed(taxiChildren.isChecked());
            hotel.setTaxiAccessible(taxiAccessible.isChecked());
            hotel.setTaxiMinAmount(min);
            HotelRepository.savePolicies(hotel);
            Toast.makeText(requireContext(), "Políticas guardadas", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();
        });
    }
}
