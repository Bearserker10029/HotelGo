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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
    /** Habitaciones elegidas para esta reserva (se puede elegir más de una). */
    private final Set<Integer> selected = new LinkedHashSet<>();
    private List<Room> shown = new ArrayList<>();
    private RoomAdapter adapter;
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
            rooms.addAll(AvailabilityRepository.freeRooms(hotelId, 0)); // la capacidad se suma entre habitaciones
        } else {
            // Mientras llega la ocupación (o sin red) se muestran por capacidad; la reserva igual se valida al confirmar
            rooms.addAll(RoomRepository.getRooms(hotelId));
        }
        shown = rooms;
        // Una habitación que dejó de estar libre (la tomó otro cliente) sale de la selección
        Set<Integer> ids = new LinkedHashSet<>();
        for (Room r : rooms) ids.add(r.getId());
        selected.retainAll(ids);
        adapter = new RoomAdapter(rooms, this::select);
        adapter.setSelectedIds(selected);
        rvRooms.setAdapter(adapter);
        updateBar();
        showEmpty(rooms.isEmpty() ? "No hay habitaciones libres para esas fechas. Prueba con otras fechas." : null);
    }

    private void showEmpty(@Nullable String message) {
        tvEmpty.setText(message);
        tvEmpty.setVisibility(message != null ? View.VISIBLE : View.GONE);
    }

    /** Toca una habitación para elegirla o quitarla; se pueden elegir varias. */
    private void select(Room room) {
        if (!SearchCriteria.hasDates()) {
            Toast.makeText(requireContext(), "Elige primero el rango de fechas", Toast.LENGTH_LONG).show();
            pickDates();
            return;
        }
        if (!selected.remove(room.getId())) selected.add(room.getId());
        if (adapter != null) adapter.setSelectedIds(selected);
        updateBar();
    }

    private int selectedCapacity() {
        int capacity = 0;
        for (Room r : shown) if (selected.contains(r.getId())) capacity += r.getGuests();
        return capacity;
    }

    /** Barra de abajo: cuántas habitaciones, cuántos huéspedes caben y el botón de continuar. */
    private void updateBar() {
        View view = getView();
        if (view == null) return;
        View bar = view.findViewById(R.id.barSelection);
        bar.setVisibility(selected.isEmpty() ? View.GONE : View.VISIBLE);
        if (selected.isEmpty()) return;
        int needed = SearchCriteria.getTotalGuests();
        int capacity = selectedCapacity();
        TextView info = view.findViewById(R.id.tvSelectionInfo);
        info.setText("Capacidad: " + capacity + " de " + needed + (needed == 1 ? " huésped" : " huéspedes")
                + (capacity < needed ? " • faltan " + (needed - capacity) + " lugares: agrega otra habitación" : ""));
        info.setTextColor(requireContext().getColor(capacity < needed ? R.color.hg_red : R.color.hg_green));
        TextView button = view.findViewById(R.id.btnContinueRooms);
        button.setText(selected.size() == 1 ? "Continuar con 1 habitación"
                : "Continuar con " + selected.size() + " habitaciones");
        button.setOnClickListener(v -> continueToConfirm());
    }

    private void continueToConfirm() {
        if (selectedCapacity() < SearchCriteria.getTotalGuests()) {
            Toast.makeText(requireContext(), "Las habitaciones elegidas no alojan a todos los huéspedes. "
                    + "Agrega otra habitación.", Toast.LENGTH_LONG).show();
            return;
        }
        int[] ids = new int[selected.size()];
        int i = 0;
        for (int id : selected) ids[i++] = id;
        Bundle args = new Bundle();
        args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotelId);
        args.putIntArray(ConfirmReservationFragment.ARG_ROOM_IDS, ids);
        args.putLong(ARG_CHECK_IN, SearchCriteria.getCheckIn().toEpochDay());
        args.putLong(ARG_CHECK_OUT, SearchCriteria.getCheckOut().toEpochDay());
        Navigation.findNavController(requireView())
                .navigate(R.id.action_roomSelectionFragment_to_confirmReservationFragment, args);
    }
}
