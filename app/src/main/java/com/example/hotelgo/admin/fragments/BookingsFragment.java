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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.hotelgo.R;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Los 4 tabs de estado filtran las 3 reservas mock comparando contra el
 * android:tag ("confirmed" | "pending" | "cancelled") de cada tarjeta.
 */
public class BookingsFragment extends Fragment {

    private List<TextView> tabs;
    private List<View> bookingCards;
    private String activeFilter = "all";

    public BookingsFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                              Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_bookings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tabAll = view.findViewById(R.id.tabAll);
        TextView tabPending = view.findViewById(R.id.tabPending);
        TextView tabConfirmed = view.findViewById(R.id.tabConfirmed);
        TextView tabCancelled = view.findViewById(R.id.tabCancelled);
        tabs = Arrays.asList(tabAll, tabPending, tabConfirmed, tabCancelled);

        bookingCards = Arrays.asList(
                view.findViewById(R.id.cardBooking1),
                view.findViewById(R.id.cardBooking2),
                view.findViewById(R.id.cardBooking3));

        tabAll.setOnClickListener(v -> selectTab(tabAll, "all"));
        tabPending.setOnClickListener(v -> selectTab(tabPending, "pending"));
        tabConfirmed.setOnClickListener(v -> selectTab(tabConfirmed, "confirmed"));
        tabCancelled.setOnClickListener(v -> selectTab(tabCancelled, "cancelled"));

        setupActionRow(view.findViewById(R.id.actionRow1), bookingCards.get(0));
        setupActionRow(view.findViewById(R.id.actionRow2), bookingCards.get(1));
        setupActionRow(view.findViewById(R.id.actionRow3), bookingCards.get(2));

        view.findViewById(R.id.btnDateRange).setOnClickListener(v -> showDateRangePicker(view));
    }

    private void selectTab(TextView selectedTab, String filter) {
        activeFilter = filter;
        for (TextView tab : tabs) {
            boolean isSelected = tab == selectedTab;
            tab.setBackgroundResource(isSelected ? R.drawable.bg_tab_active : 0);
        }
        applyFilter();
    }

    private void applyFilter() {
        for (View card : bookingCards) {
            boolean matches = activeFilter.equals("all") || activeFilter.equals(card.getTag());
            card.setVisibility(matches ? View.VISIBLE : View.GONE);
        }
    }

    private void setupActionRow(View actionRow, View card) {
        ViewGroup row = (ViewGroup) actionRow;
        TextView btnCall = (TextView) row.getChildAt(1);
        TextView btnDetails = (TextView) row.getChildAt(3);
        TextView guestName = (TextView) ((ViewGroup) ((ViewGroup) card).getChildAt(0)).getChildAt(0);

        btnCall.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Llamando a " + guestName.getText() + "…", Toast.LENGTH_SHORT).show());

        btnDetails.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle(guestName.getText())
                .setMessage("Aquí se mostrará el detalle completo de la reserva (pago, huéspedes, notas).")
                .setPositiveButton("Cerrar", null)
                .show());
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
