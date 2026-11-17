package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.AirportAdapter;
import com.example.hotelgo.client.viewmodel.ClientTaxiViewModel;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.model.Hotel;

import java.util.Locale;

/** Solicitud del taxi gratuito hotel → aeropuerto, ofrecida al hacer checkout. */
public class RequestTaxiFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_request_taxi, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        Hotel hotel = HotelRepository.findById(args != null ? args.getInt(HotelDetailFragment.ARG_HOTEL_ID, 1) : 1);

        ((TextView) view.findViewById(R.id.tvOriginName)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvOriginAddress)).setText(hotel.getAddress());
        ((TextView) view.findViewById(R.id.tvBenefitSubtitle)).setText(String.format(Locale.US,
                "Tu reserva superó el monto mínimo del hotel (S/ %,.2f)", TaxiRepository.getMinAmount(hotel.getId())));

        TextView tvDestination = view.findViewById(R.id.tvDestination);
        AirportAdapter airportAdapter = new AirportAdapter(TaxiRepository.getAirports(hotel.getId()),
                airport -> tvDestination.setText(airport.getName()));
        tvDestination.setText(airportAdapter.getSelected().getName());

        RecyclerView rvAirports = view.findViewById(R.id.rvAirports);
        rvAirports.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvAirports.setAdapter(airportAdapter);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnConfirmTaxi).setOnClickListener(v -> {
            String notes = ((android.widget.EditText) view.findViewById(R.id.etDriverNotes)).getText().toString();
            new ViewModelProvider(requireActivity()).get(ClientTaxiViewModel.class)
                    .requestTaxi(hotel, airportAdapter.getSelected(), notes);
            Navigation.findNavController(v).navigate(R.id.action_requestTaxiFragment_to_taxiTrackingFragment);
        });
    }
}
