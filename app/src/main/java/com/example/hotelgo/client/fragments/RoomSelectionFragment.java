package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.RoomAdapter;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Reservation;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public class RoomSelectionFragment extends Fragment {

    public static final String ARG_CHECK_IN = "checkInEpochDay";
    public static final String ARG_CHECK_OUT = "checkOutEpochDay";

    private LocalDate checkIn;
    private LocalDate checkOut;

    private TextView tvStayDates;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_room_selection, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        checkIn = com.example.hotelgo.client.SearchCriteria.getCheckIn();
        checkOut = com.example.hotelgo.client.SearchCriteria.getCheckOut();
        tvStayDates = view.findViewById(R.id.tvStayDates);
        showDates();

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnEdit).setOnClickListener(v -> showDatePicker());

        RecyclerView rv = view.findViewById(R.id.rvRooms);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        int hotelId = getArguments() != null ? getArguments().getInt(HotelDetailFragment.ARG_HOTEL_ID, 0) : 0;
        java.util.List<com.example.hotelgo.model.Room> available = new java.util.ArrayList<>();
        for (com.example.hotelgo.model.Room room : RoomRepository.getRooms(hotelId)) {
            if (room.getGuests() >= com.example.hotelgo.client.SearchCriteria.getTotalGuests()) available.add(room);
        }
        rv.setAdapter(new RoomAdapter(available, room -> {
            if (checkIn == null || checkOut == null) {
                android.widget.Toast.makeText(requireContext(), "Elige primero el rango de fechas", android.widget.Toast.LENGTH_LONG).show();
                showDatePicker();
                return;
            }
            Bundle args = new Bundle();
            args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotelId);
            args.putInt(ConfirmReservationFragment.ARG_ROOM_ID, room.getId());
            args.putLong(ARG_CHECK_IN, checkIn.toEpochDay());
            args.putLong(ARG_CHECK_OUT, checkOut.toEpochDay());
            Navigation.findNavController(view)
                    .navigate(R.id.action_roomSelectionFragment_to_confirmReservationFragment, args);
        }));
    }

    private void showDatePicker() {
        // MaterialDatePicker trabaja en milisegundos UTC
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.from(toUtcMillis(LocalDate.now())))
                .build();

        MaterialDatePicker.Builder<Pair<Long, Long>> builder = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Fechas de tu estadía")
                .setCalendarConstraints(constraints);
        if (checkIn != null && checkOut != null) {
            builder.setSelection(new Pair<>(toUtcMillis(checkIn), toUtcMillis(checkOut)));
        }
        MaterialDatePicker<Pair<Long, Long>> picker = builder.build();

        picker.addOnPositiveButtonClickListener(selection -> {
            LocalDate from = fromUtcMillis(selection.first);
            LocalDate to = fromUtcMillis(selection.second);
            if (!to.isAfter(from)) to = from.plusDays(1); // mínimo 1 noche
            checkIn = from;
            checkOut = to;
            showDates();
        });
        picker.show(getParentFragmentManager(), "stayDates");
    }

    private void showDates() {
        if (checkIn == null || checkOut == null) {
            tvStayDates.setText("Elige tus fechas");
            return;
        }
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
        tvStayDates.setText(Reservation.formatRange(checkIn, checkOut)
                + " (" + nights + (nights == 1 ? " noche)" : " noches)"));
    }

    private static long toUtcMillis(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    private static LocalDate fromUtcMillis(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate();
    }
}
