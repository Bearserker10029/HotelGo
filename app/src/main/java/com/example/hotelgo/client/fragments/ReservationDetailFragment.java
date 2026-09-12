package com.example.hotelgo.client.fragments;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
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

public class ReservationDetailFragment extends Fragment {

    // Coordenadas de ejemplo de Kuntur Wasi Boutique (Cusco, Centro Histórico).
    private static final String HOTEL_LAT = "-13.5183";
    private static final String HOTEL_LNG = "-71.9781";
    private static final String HOTEL_NAME = "Kuntur Wasi Boutique";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_reservation_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.mapPreview).setOnClickListener(v -> openInGoogleMaps());

        view.findViewById(R.id.btnRequestTaxi).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_reservationDetailFragment_to_requestTaxiFragment));

        view.findViewById(R.id.btnContactHotel).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_reservationDetailFragment_to_chatFragment));

        view.findViewById(R.id.btnCancelReservation).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show());
    }

    private void openInGoogleMaps() {
        Uri uri = Uri.parse("geo:" + HOTEL_LAT + "," + HOTEL_LNG
                + "?q=" + HOTEL_LAT + "," + HOTEL_LNG + "(" + Uri.encode(HOTEL_NAME) + ")");
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + HOTEL_LAT + "," + HOTEL_LNG);
            startActivity(new Intent(Intent.ACTION_VIEW, webUri));
        }
    }
}
