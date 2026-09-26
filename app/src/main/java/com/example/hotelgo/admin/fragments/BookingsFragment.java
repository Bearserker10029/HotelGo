package com.example.hotelgo.admin.fragments;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.example.hotelgo.adapter.BookingAdapter;
import com.example.hotelgo.admin.viewmodel.AdminBookingsViewModel;
import com.example.hotelgo.model.Booking;

import java.util.Calendar;
import java.util.Locale;

public class BookingsFragment extends Fragment {

    private AdminBookingsViewModel viewModel;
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

        viewModel = new ViewModelProvider(this).get(AdminBookingsViewModel.class);

        RecyclerView rvBookings = view.findViewById(R.id.rvBookings);
        rvBookings.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BookingAdapter(java.util.Collections.emptyList(), requireContext(),
                new BookingAdapter.OnBookingClickListener() {
                    @Override
                    public void onBookingClick(Booking booking) {
                        Bundle args = new Bundle();
                        args.putInt(AdminReservationDetailFragment.ARG_BOOKING_ID, booking.getId());
                        Navigation.findNavController(view).navigate(R.id.action_adminBookingsFragment_to_adminReservationDetailFragment, args);
                    }

                    @Override
                    public void onCallClick(Booking booking) {
                        Toast.makeText(requireContext(), "Llamando a " + booking.getHuesped() + "…", Toast.LENGTH_SHORT).show();
                    }
                });
        rvBookings.setAdapter(adapter);

        // LiveData: lista filtrada (estado + búsqueda) calculada en el ViewModel
        viewModel.getVisibles().observe(getViewLifecycleOwner(),
                lista -> adapter.setItems(lista));

        view.findViewById(R.id.tabAll).setOnClickListener(v -> { selectTab(view, R.id.tabAll); viewModel.setEstado("all"); });
        view.findViewById(R.id.tabPending).setOnClickListener(v -> { selectTab(view, R.id.tabPending); viewModel.setEstado("pending"); });
        view.findViewById(R.id.tabConfirmed).setOnClickListener(v -> { selectTab(view, R.id.tabConfirmed); viewModel.setEstado("confirmed"); });
        view.findViewById(R.id.tabCancelled).setOnClickListener(v -> { selectTab(view, R.id.tabCancelled); viewModel.setEstado("cancelled"); });

        view.findViewById(R.id.btnDateRange).setOnClickListener(v -> showDateRangePicker(view));

        // Buscador en vivo (id agregado al XML: etSearchBooking)
        EditText etSearch = view.findViewById(R.id.etSearchBooking);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setQuery(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refleja confirmaciones o cancelaciones hechas en el detalle
        viewModel.cargarDatos();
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
