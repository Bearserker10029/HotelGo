package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

public class SuperadminHotelsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_hotels, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Navegación hacia la pantalla de Agregar Hotel
        view.findViewById(R.id.fabAddHotel).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_hotels_to_addHotel));

        // Evento para abrir los detalles del hotel
        View.OnClickListener openHotelDetails = v ->
                Navigation.findNavController(v).navigate(R.id.action_hotels_to_hotelDetails);

        // Se asigna el evento a las tarjetas estáticas actuales
        view.findViewById(R.id.cardHotelKuntur).setOnClickListener(openHotelDetails);
        view.findViewById(R.id.cardHotelCasaAndina).setOnClickListener(openHotelDetails);
        view.findViewById(R.id.cardHotelColca).setOnClickListener(openHotelDetails);
        view.findViewById(R.id.cardHotelMancora).setOnClickListener(openHotelDetails);
    }
}