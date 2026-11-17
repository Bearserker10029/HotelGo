package com.example.hotelgo.client.fragments;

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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.RoomAdapter;
import com.example.hotelgo.client.SearchCriteria;
import com.example.hotelgo.client.StayDatesPicker;
import com.example.hotelgo.data.AvailabilityRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.model.Room;

import java.util.ArrayList;
import java.util.List;

/**
 * Habitaciones del hotel para las fechas que el cliente eligió al inicio (Inicio o Buscar). Solo se listan
 * las que tienen capacidad para los huéspedes y están libres todas esas noches. Si cambia las fechas aquí,
 * cambian para toda la búsqueda.
 */
public class RoomSelectionFragment extends Fragment {

    public static final String ARG_CHECK_IN = "checkInEpochDay";
    public static final String ARG_CHECK_OUT = "checkOutEpochDay";

    private TextView tvStayDates;
    private RecyclerView rvRooms;
    private TextView tvEmpty;
    private int hotelId;
    private final Runnable onDataChanged = () -> {
        View v = getView();
        if (v != null) v.post(this::render);
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_room_selection, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        hotelId = getArguments() != null ? getArguments().getInt(HotelDetailFragment.ARG_HOTEL_ID, 0) : 0;
        tvStayDates = view.findViewById(R.id.tvStayDates);
        rvRooms = view.findViewById(R.id.rvRooms);
        tvEmpty = view.findViewById(R.id.tvRoomsEmpty);
        rvRooms.setLayoutManager(new LinearLayoutManager(requireContext()));

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.btnEdit).setOnClickListener(v -> pickDates());

        // Sin fechas no se puede saber qué está libre: se piden antes de mostrar nada
        if (savedInstanceState == null && !SearchCriteria.hasDates()) pickDates();
    }

    @Override
    public void onStart() {
        super.onStart();
        SearchCriteria.addListener(onDataChanged);
        AvailabilityRepository.addListener(onDataChanged);
        RoomRepository.addListener(onDataChanged);
        render();
    }

    @Override
    public void onStop() {
        super.onStop();
        SearchCriteria.removeListener(onDataChanged);
        AvailabilityRepository.removeListener(onDataChanged);
        RoomRepository.removeListener(onDataChanged);
    }

    private void pickDates() {
        StayDatesPicker.show(getParentFragmentManager(), null);
    }

    private void render() {
        if (getView() == null) return;
        if (!SearchCriteria.hasDates()) {
            tvStayDates.setText("Elige tus fechas");
            rvRooms.setAdapter(new RoomAdapter(new ArrayList<>(), room -> { }));
            showEmpty("Elige las fechas de tu estadía para ver qué habitaciones están libres.");
            return;
        }
        int nights = (int) (SearchCriteria.getCheckOut().toEpochDay() - SearchCriteria.getCheckIn().toEpochDay());
        tvStayDates.setText(Reservation.formatRange(SearchCriteria.getCheckIn(), SearchCriteria.getCheckOut())
                + " (" + nights + (nights == 1 ? " noche)" : " noches)"));

        AvailabilityRepository.request(SearchCriteria.getCheckIn(), SearchCriteria.getCheckOut());
        boolean ready = AvailabilityRepository.isReady(SearchCriteria.getCheckIn(), SearchCriteria.getCheckOut());
        List<Room> rooms = new ArrayList<>();
        if (ready) {
            rooms.addAll(AvailabilityRepository.freeRooms(hotelId, SearchCriteria.getTotalGuests()));
        } else {
            // Mientras llega la ocupación (o sin red) se muestran por capacidad; la reserva igual se valida al confirmar
            for (Room room : RoomRepository.getRooms(hotelId)) {
                if (room.getGuests() >= SearchCriteria.getTotalGuests()) rooms.add(room);
            }
        }
        rvRooms.setAdapter(new RoomAdapter(rooms, this::select));
        showEmpty(rooms.isEmpty() ? "No hay habitaciones libres para esas fechas y " + SearchCriteria.guestsLabel()
                + ". Prueba con otras fechas." : null);
    }

    private void showEmpty(@Nullable String message) {
        tvEmpty.setText(message);
        tvEmpty.setVisibility(message != null ? View.VISIBLE : View.GONE);
    }

    private void select(Room room) {
        if (!SearchCriteria.hasDates()) {
            Toast.makeText(requireContext(), "Elige primero el rango de fechas", Toast.LENGTH_LONG).show();
            pickDates();
            return;
        }
        Bundle args = new Bundle();
        args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotelId);
        args.putInt(ConfirmReservationFragment.ARG_ROOM_ID, room.getId());
        args.putLong(ARG_CHECK_IN, SearchCriteria.getCheckIn().toEpochDay());
        args.putLong(ARG_CHECK_OUT, SearchCriteria.getCheckOut().toEpochDay());
        Navigation.findNavController(requireView())
                .navigate(R.id.action_roomSelectionFragment_to_confirmReservationFragment, args);
    }
}
