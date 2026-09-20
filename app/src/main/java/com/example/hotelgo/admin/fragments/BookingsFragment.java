package com.example.hotelgo.admin.fragments;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.BookingAdapter;
import com.example.hotelgo.model.Booking;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BookingsFragment extends Fragment {

    private BookingAdapter adapter;

    public BookingsFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                              Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_bookings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        List<Booking> bookings = Arrays.asList(
                new Booking("Rodrigo Huamán", "Doble Superior", "Oct 15", "Oct 18", "confirmed"),
                new Booking("María Gutiérrez", "Suite Imperial", "Oct 22", "Oct 25", "pending"),
                new Booking("Luis Paredes", "Simple", "Oct 16", "Oct 19", "cancelled"),
                new Booking("Ana Torres", "Deluxe Vista", "Nov 01", "Nov 04", "confirmed"),
                new Booking("Carlos Flores", "Doble Superior", "Nov 10", "Nov 13", "pending")
        );

        RecyclerView rvBookings = view.findViewById(R.id.rvBookings);
        rvBookings.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BookingAdapter(bookings, requireContext(), new BookingAdapter.OnBookingClickListener() {
            @Override
            public void onBookingClick(Booking booking) {
                new AlertDialog.Builder(requireContext())
                        .setTitle(booking.getHuesped())
                        .setMessage(booking.getHabitacion() + "\n"
                                + booking.getFechaCheckin() + " → " + booking.getFechaCheckout()
                                + "\n\nAquí se mostrará el detalle completo de la reserva (pago, huéspedes, notas).")
                        .setPositiveButton("Cerrar", null)
                        .show();
            }

            @Override
            public void onCallClick(Booking booking) {
                Toast.makeText(requireContext(), "Llamando a " + booking.getHuesped() + "…", Toast.LENGTH_SHORT).show();
            }
        });
        rvBookings.setAdapter(adapter);

        view.findViewById(R.id.tabAll).setOnClickListener(v -> { selectTab(view, R.id.tabAll); adapter.filtrar("all"); });
        view.findViewById(R.id.tabPending).setOnClickListener(v -> { selectTab(view, R.id.tabPending); adapter.filtrar("pending"); });
        view.findViewById(R.id.tabConfirmed).setOnClickListener(v -> { selectTab(view, R.id.tabConfirmed); adapter.filtrar("confirmed"); });
        view.findViewById(R.id.tabCancelled).setOnClickListener(v -> { selectTab(view, R.id.tabCancelled); adapter.filtrar("cancelled"); });

        view.findViewById(R.id.btnDateRange).setOnClickListener(v -> showDateRangePicker(view));
    }

    private void selectTab(View root, int selectedId) {
        int[] tabIds = {R.id.tabAll, R.id.tabPending, R.id.tabConfirmed, R.id.tabCancelled};
        for (int id : tabIds) {
            root.findViewById(id).setBackgroundResource(id == selectedId ? R.drawable.bg_tab_active : 0);
        }
    }

    private void showDateRangePicker(View view) {
        Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(requireContext(), (picker, year, month, dayOfMonth) -> {
            TextView tvDateRange = view.findViewById(R.id.tvDateRange);
            String label = String.format(Locale.getDefault(), "Desde %02d/%02d/%d", dayOfMonth, month + 1, year);
            tvDateRange.setText(label);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }
}
