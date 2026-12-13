package com.example.hotelgo.client.fragments;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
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
    /** true = llegada (aeropuerto → hotel). */
    public static final String ARG_PICKUP = "pickup";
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
        String reservationCode = args != null ? args.getString(ARG_RESERVATION_CODE) : null;
        boolean pickup = args != null && args.getBoolean(ARG_PICKUP, false);
        // Ya hay un viaje activo para ESTA reserva (p. ej. se volvió a esta pantalla con "Atrás"): se va
        // directo al seguimiento en vez de dejar pedir otro.
        if (reservationCode != null && reservationCode.equals(
                com.example.hotelgo.data.ClientTaxiPreferences.getReservationCode(requireContext()))) {
            Toast.makeText(requireContext(), "Ya tienes un taxi pedido para esta reserva", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigate(R.id.action_requestTaxiFragment_to_taxiTrackingFragment);
            return;
        }
        ((TextView) view.findViewById(R.id.tvOriginName)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvOriginAddress)).setText(hotel.getAddress());
        ((TextView) view.findViewById(R.id.tvBenefitSubtitle)).setText("Lo paga " + hotel.getName() + ". Sujeto a sus condiciones.");
        com.example.hotelgo.model.Reservation booked = reservationCode == null ? null
                : com.example.hotelgo.data.ReservationRepository.findByCode(reservationCode);
        com.example.hotelgo.model.HotelService transfer =
                com.example.hotelgo.data.HotelServiceRepository.transferForHotel(hotel.getId(), pickup);
        double fee = booked == null ? com.example.hotelgo.data.Traslado.NO_DISPONIBLE
                : com.example.hotelgo.data.Traslado.costo(transfer, booked.getTotal(), hotel.getTaxiMinAmount());
        if (fee == com.example.hotelgo.data.Traslado.NO_DISPONIBLE) {
            Toast.makeText(requireContext(), "Este hotel ya no ofrece ese traslado", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        if (fee > 0) {
            String price = String.format(Locale.US, "S/ %.2f", fee);
            ((TextView) view.findViewById(R.id.tvBenefitTitle)).setText("Traslado pagado");
            ((TextView) view.findViewById(R.id.tvBenefitSubtitle)).setText("Se suma a la cuenta de tu reserva al pedirlo.");
            ((TextView) view.findViewById(R.id.tvTaxiCost)).setText(price);
        }
        if (pickup) {
            ((TextView) view.findViewById(R.id.tvRequestTitle)).setText("Traslado desde el aeropuerto");
            ((TextView) view.findViewById(R.id.tvHotelLabel)).setText("DESTINO • HOTEL");
            ((TextView) view.findViewById(R.id.tvAirportLabel)).setText("ORIGEN • AEROPUERTO");
            ((TextView) view.findViewById(R.id.tvAirportQuestion)).setText("Elige a qué aeropuerto llegas");
            ((TextView) view.findViewById(R.id.tvPickupTime)).setText("En el aeropuerto, a la hora que elijas");
        }
        EditText etPassengers = view.findViewById(R.id.etTaxiPassengers);
        EditText etChildren = view.findViewById(R.id.etTaxiChildren);
        EditText etPets = view.findViewById(R.id.etTaxiPets);
        CheckBox cbAccessible = view.findViewById(R.id.cbTaxiAccessible);
        etPassengers.setText(String.valueOf(ClientTaxiViewModel.guestsOf(reservationCode,
                com.example.hotelgo.client.SearchCriteria.getTotalGuests())));
        etChildren.setText(String.valueOf(com.example.hotelgo.client.SearchCriteria.getChildren()));
        etPets.setText(String.valueOf(com.example.hotelgo.client.SearchCriteria.getPets()));
        // Con reserva, manda lo que se declaró al reservar (no la última búsqueda)
        com.example.hotelgo.model.Reservation reservation = reservationCode == null ? null
                : com.example.hotelgo.data.ReservationRepository.findByCode(reservationCode);
        if (reservation != null) {
            etChildren.setText(String.valueOf(reservation.getChildren()));
            etPets.setText(String.valueOf(reservation.getPets()));
            cbAccessible.setChecked(reservation.isAccessibleNeeded());
        }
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
        TextView btnConfirm = view.findViewById(R.id.btnConfirmTaxi);
        ClientTaxiViewModel viewModel = new ViewModelProvider(requireActivity()).get(ClientTaxiViewModel.class);
        // El pedido se muestra como "en curso" solo cuando el servidor confirma que lo creó (tiene serverId);
        // antes se navegaba a Seguimiento de inmediato, como si el viaje ya existiera, sin esperar esa respuesta.
        viewModel.getService().observe(getViewLifecycleOwner(), servicio -> {
            if (servicio != null && servicio.getServerId() != null) {
                Navigation.findNavController(view).navigate(R.id.action_requestTaxiFragment_to_taxiTrackingFragment);
            }
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), texto -> {
            if (texto == null) return;
            viewModel.consumeMessage();
            btnConfirm.setEnabled(true);
            btnConfirm.setText("Confirmar pedido");
            Toast.makeText(requireContext(), texto, Toast.LENGTH_LONG).show();
        });
        btnConfirm.setOnClickListener(v -> {
            if (finalAdapter == null || scheduledAt == null) {
                Toast.makeText(requireContext(), finalAdapter == null
                        ? "No se pueden calcular destinos: el hotel aún no registra su ubicación" : "Elige la fecha y hora del viaje", Toast.LENGTH_LONG).show();
                return;
            }
            if (scheduledAt.isBefore(LocalDateTime.now())) {
                Toast.makeText(requireContext(), "Elige una hora posterior a la actual ("
                        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.US)) + ")",
                        Toast.LENGTH_LONG).show(); return;
            }
            int passengers = number(etPassengers);
            int children = number(etChildren);
            int pets = number(etPets);
            boolean accessible = cbAccessible.isChecked();
            String problem = passengers < 1 ? "Indica cuántas personas viajan"
                    : children >= passengers ? "Debe viajar al menos un adulto"
                    : null;
            if (problem != null) {
                Toast.makeText(requireContext(), problem, Toast.LENGTH_LONG).show();
                return;
            }
            String notes = ((android.widget.EditText) view.findViewById(R.id.etDriverNotes)).getText().toString();
            // Deshabilitado de inmediato: un doble toque no debe pedir el taxi dos veces mientras se espera al servidor
            btnConfirm.setEnabled(false);
            btnConfirm.setText("Pidiendo taxi…");
            viewModel.requestTaxi(hotel, finalAdapter.getSelected(), notes, scheduledAt.toString(), reservationCode,
                    pickup, passengers, children, pets, accessible);
        });
    }
    private static int number(EditText field) {
        try {
            return Integer.parseInt(field.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
    private void pickDateTime(TextView target) {
        // Los selectores proponen un horario FUTURO (ahora + 15 min): proponer la hora actual hacía que el
        // pedido se rechazara con "Elige un horario futuro" apenas se aceptaba el valor por defecto
        LocalDateTime start = LocalDateTime.now().plusMinutes(15);
        DatePickerDialog dateDialog = new DatePickerDialog(requireContext(), (picker, year, month, day) ->
                new TimePickerDialog(requireContext(), (time, hour, minute) -> {
                    scheduledAt = LocalDateTime.of(year, month + 1, day, hour, minute);
                    String texto = scheduledAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm", Locale.US));
                    target.setText(texto);
                    View root = getView();
                    TextView pickup = root != null ? root.findViewById(R.id.tvPickupTime) : null;
                    if (pickup != null) pickup.setText((getArguments() != null && getArguments().getBoolean(ARG_PICKUP, false)
                            ? "En el aeropuerto, " : "En recepción, ") + texto);
                }, start.getHour(), start.getMinute(), true).show(),
                start.getYear(), start.getMonthValue() - 1, start.getDayOfMonth());
        dateDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dateDialog.show();
    }
}
