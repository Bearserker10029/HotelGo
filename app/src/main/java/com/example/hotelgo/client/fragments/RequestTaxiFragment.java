package com.example.hotelgo.client.fragments;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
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
import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class RequestTaxiFragment extends Fragment {
    /** Código HG de la reserva que hizo checkout: es el que recibe la API de taxis. */
    public static final String ARG_RESERVATION_CODE = "reservationCode";
    private LocalDateTime scheduledAt;
    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                                                 @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_request_taxi, container, false);
    }
    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        Bundle args = getArguments();
        Hotel hotel = HotelRepository.findById(args != null ? args.getInt(HotelDetailFragment.ARG_HOTEL_ID, 0) : 0);
        if (hotel == null) {
            Toast.makeText(requireContext(), "Hotel no disponible", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view).navigateUp(); return;
        }
        ((TextView) view.findViewById(R.id.tvOriginName)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvOriginAddress)).setText(hotel.getAddress());
        ((TextView) view.findViewById(R.id.tvBenefitSubtitle)).setText("Servicio adicional sujeto a las condiciones del hotel");
        List<Airport> airports = TaxiRepository.getAirports(hotel.getId());
        TextView destination = view.findViewById(R.id.tvDestination);
        RecyclerView rvAirports = view.findViewById(R.id.rvAirports);
        rvAirports.setLayoutManager(new LinearLayoutManager(requireContext()));
        AirportAdapter adapter = null;
        if (!airports.isEmpty()) {
            adapter = new AirportAdapter(airports, airport -> destination.setText(airport.getName()));
            destination.setText(adapter.getSelected().getName());
            rvAirports.setAdapter(adapter);
        } else {
            destination.setText("El hotel aún no registra su ubicación");
        }
        TextView schedule = view.findViewById(R.id.btnTaxiSchedule);
        schedule.setOnClickListener(v -> pickDateTime(schedule));
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        AirportAdapter finalAdapter = adapter;
        view.findViewById(R.id.btnConfirmTaxi).setOnClickListener(v -> {
            if (!TaxiRepository.hasLocation(hotel)) {
                // La API rechaza el pedido sin la dirección del hotel y sin su ubicación no hay destinos que calcular
                Toast.makeText(requireContext(),
                        "No se puede pedir el taxi: el hotel aún no registra su dirección y ubicación", Toast.LENGTH_LONG).show();
                return;
            }
            if (finalAdapter == null || scheduledAt == null) {
                Toast.makeText(requireContext(), finalAdapter == null
                        ? "No se pueden calcular destinos: el hotel aún no registra su ubicación" : "Elige la fecha y hora del viaje", Toast.LENGTH_LONG).show();
                return;
            }
            if (scheduledAt.isBefore(LocalDateTime.now())) {
                Toast.makeText(requireContext(), "Elige un horario futuro", Toast.LENGTH_SHORT).show(); return;
            }
            String notes = ((android.widget.EditText) view.findViewById(R.id.etDriverNotes)).getText().toString();
            new ViewModelProvider(requireActivity()).get(ClientTaxiViewModel.class)
                    .requestTaxi(hotel, finalAdapter.getSelected(), notes, scheduledAt.toString(),
                            args != null ? args.getString(ARG_RESERVATION_CODE) : null);
            Navigation.findNavController(v).navigate(R.id.action_requestTaxiFragment_to_taxiTrackingFragment);
        });
    }
    private void pickDateTime(TextView target) {
        LocalDateTime now = LocalDateTime.now();
        new DatePickerDialog(requireContext(), (picker, year, month, day) ->
                new TimePickerDialog(requireContext(), (time, hour, minute) -> {
                    scheduledAt = LocalDateTime.of(year, month + 1, day, hour, minute);
                    target.setText(scheduledAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm", Locale.US)));
                }, now.getHour(), now.getMinute(), true).show(), now.getYear(), now.getMonthValue() - 1, now.getDayOfMonth()).show();
    }
}
