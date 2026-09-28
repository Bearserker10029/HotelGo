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

    private static final int DEFAULT_NIGHTS = 3;

    // Se conservan mientras el fragment siga en el back stack (volver desde Confirmar)
    private LocalDate checkIn = LocalDate.now().plusDays(7);
    private LocalDate checkOut = checkIn.plusDays(DEFAULT_NIGHTS);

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

        tvStayDates = view.findViewById(R.id.tvStayDates);
        showDates();

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnEdit).setOnClickListener(v -> showDatePicker());

        RecyclerView rv = view.findViewById(R.id.rvRooms);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        int hotelId = getArguments() != null ? getArguments().getInt(HotelDetailFragment.ARG_HOTEL_ID, 1) : 1;
        rv.setAdapter(new RoomAdapter(RoomRepository.getRooms(hotelId), room -> {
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

        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Fechas de tu estadía")
                .setSelection(new Pair<>(toUtcMillis(checkIn), toUtcMillis(checkOut)))
                .setCalendarConstraints(constraints)
                .build();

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
